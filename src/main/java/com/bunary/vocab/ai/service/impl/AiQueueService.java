package com.bunary.vocab.ai.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.BiFunction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.bunary.vocab.ai.dto.response.AiQueueTicketResponse;
import com.bunary.vocab.ai.model.AiQueueTicket;
import com.bunary.vocab.ai.model.AiTicketStatus;
import com.bunary.vocab.ai.model.AiTicketType;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service hàng đợi AI dùng chung trên Redis với các worker chạy nền.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiQueueService implements IAiQueueService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.queue.workers:2}")
    private int workerCount;

    @Value("${ai.queue.max-size:40}")
    private int maxQueueSize;

    @Value("${ai.queue.max-active-per-user:1}")
    private int maxActivePerUser;

    private static final String QUEUE_KEY = "ai:queue:pending";
    private static final String TICKET_KEY_PREFIX = "ai:ticket:";
    private static final String USER_ACTIVE_KEY_PREFIX = "ai:user:";
    private static final String USER_ACTIVE_KEY_SUFFIX = ":active";
    private static final Duration TICKET_TTL = Duration.ofMinutes(10);

    private final Map<AiTicketType, BiFunction<UUID, String, Object>> handlers = new ConcurrentHashMap<>();
    private final Semaphore pendingJobs = new Semaphore(0);
    private ExecutorService workerPool;
    private volatile boolean running = false;

    @PostConstruct
    public void startWorkers() {
        int count = Math.max(1, workerCount);
        running = true;
        recoverPendingPermits();
        workerPool = Executors.newFixedThreadPool(count);
        for (int i = 1; i <= count; i++) {
            final int workerId = i;
            workerPool.submit(() -> runWorkerLoop(workerId));
        }
        log.info("Started {} AI queue worker(s) (on-demand wakeup).", count);
    }

    @PreDestroy
    public void stopWorkers() {
        running = false;
        if (workerPool != null) {
            workerPool.shutdownNow();
        }
        log.info("Stopped AI queue workers.");
    }

    @Override
    public void registerHandler(AiTicketType type, BiFunction<UUID, String, Object> handler) {
        handlers.put(type, handler);
    }

    @Override
    public AiQueueTicketResponse enqueue(UUID userId, AiTicketType type, Object payload) {
        String userActiveKey = userActiveKey(userId);
        Long activeCount = redisTemplate.opsForSet().size(userActiveKey);
        if (activeCount != null && activeCount >= maxActivePerUser) {
            throw new ApiException(ErrorCode.AI_USER_QUEUE_LIMIT);
        }

        Long queueSize = redisTemplate.opsForList().size(QUEUE_KEY);
        if (queueSize != null && queueSize >= maxQueueSize) {
            throw new ApiException(ErrorCode.AI_QUEUE_FULL);
        }

        String ticketId = UUID.randomUUID().toString();
        String payloadJson = serializeJson(payload);
        Instant now = Instant.now();

        AiQueueTicket ticket = AiQueueTicket.builder()
                .ticketId(ticketId)
                .userId(userId)
                .type(type)
                .payload(payloadJson)
                .status(AiTicketStatus.QUEUED)
                .createdAt(now)
                .updatedAt(now)
                .build();

        saveTicket(ticket);
        redisTemplate.opsForSet().add(userActiveKey, ticketId);
        redisTemplate.expire(userActiveKey, TICKET_TTL);
        Long position = redisTemplate.opsForList().rightPush(QUEUE_KEY, ticketId);
        pendingJobs.release();

        return AiQueueTicketResponse.builder()
                .ticketId(ticketId)
                .type(type)
                .status(AiTicketStatus.QUEUED)
                .position(position != null ? position : 1L)
                .build();
    }

    @Override
    public AiQueueTicketResponse getTicket(String ticketId, UUID userId) {
        AiQueueTicket ticket = loadTicket(ticketId);
        if (ticket == null) {
            throw new ApiException(ErrorCode.AI_TICKET_NOT_FOUND);
        }
        if (ticket.getUserId() == null || !ticket.getUserId().equals(userId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        Long position = null;
        if (ticket.getStatus() == AiTicketStatus.QUEUED) {
            Long idx = redisTemplate.opsForList().indexOf(QUEUE_KEY, ticketId);
            if (idx != null) {
                position = idx + 1;
            }
        }

        Object parsedResult = null;
        if (ticket.getStatus() == AiTicketStatus.COMPLETED && ticket.getResult() != null) {
            try {
                parsedResult = objectMapper.readTree(ticket.getResult());
            } catch (Exception e) {
                parsedResult = ticket.getResult();
            }
        }

        return AiQueueTicketResponse.builder()
                .ticketId(ticket.getTicketId())
                .type(ticket.getType())
                .status(ticket.getStatus())
                .position(position)
                .result(parsedResult)
                .error(ticket.getError())
                .build();
    }

    private void recoverPendingPermits() {
        try {
            Long pendingCount = redisTemplate.opsForList().size(QUEUE_KEY);
            if (pendingCount != null && pendingCount > 0) {
                int permits = (int) Math.min(pendingCount, Integer.MAX_VALUE);
                pendingJobs.release(permits);
                log.info("Recovered {} pending AI queue ticket(s) from Redis.", permits);
            }
        } catch (Exception e) {
            log.warn("Failed to check pending AI queue tickets on startup: {}", e.getMessage());
        }
    }

    private void runWorkerLoop(int workerId) {
        log.info("AI Queue Worker-{} started.", workerId);
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                pendingJobs.acquire();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }

            if (!running || Thread.currentThread().isInterrupted()) {
                break;
            }

            try {
                String ticketId = redisTemplate.opsForList().leftPop(QUEUE_KEY);
                if (ticketId == null) {
                    continue;
                }
                processTicket(workerId, ticketId);
            } catch (Exception e) {
                if (!running || Thread.currentThread().isInterrupted()) {
                    break;
                }
                pendingJobs.release();
                log.warn("AI Queue Worker-{} Redis pop error: {}", workerId, e.getMessage());
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        log.info("AI Queue Worker-{} exited.", workerId);
    }

    private void processTicket(int workerId, String ticketId) {
        AiQueueTicket ticket = loadTicket(ticketId);
        if (ticket == null) {
            return;
        }

        try {
            ticket.setStatus(AiTicketStatus.PROCESSING);
            ticket.setUpdatedAt(Instant.now());
            saveTicket(ticket);

            BiFunction<UUID, String, Object> handler = handlers.get(ticket.getType());
            if (handler == null) {
                throw new IllegalStateException("Chưa đăng ký handler cho loại tác vụ AI: " + ticket.getType());
            }

            Object result = handler.apply(ticket.getUserId(), ticket.getPayload());
            ticket.setResult(serializeJson(result));
            ticket.setStatus(AiTicketStatus.COMPLETED);
            ticket.setUpdatedAt(Instant.now());
            saveTicket(ticket);
            log.info("AI Queue Worker-{} completed ticket [{}] ({})", workerId, ticketId, ticket.getType());
        } catch (Exception e) {
            log.warn("AI Queue Worker-{} failed ticket [{}]: {}", workerId, ticketId, e.getMessage());
            ticket.setStatus(AiTicketStatus.FAILED);
            ticket.setError(e.getMessage() != null ? e.getMessage() : "Xử lý AI thất bại, vui lòng thử lại!");
            ticket.setUpdatedAt(Instant.now());
            saveTicket(ticket);
        } finally {
            if (ticket.getUserId() != null) {
                try {
                    redisTemplate.opsForSet().remove(userActiveKey(ticket.getUserId()), ticketId);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void saveTicket(AiQueueTicket ticket) {
        redisTemplate.opsForValue().set(ticketKey(ticket.getTicketId()), serializeJson(ticket), TICKET_TTL);
    }

    private AiQueueTicket loadTicket(String ticketId) {
        String raw = redisTemplate.opsForValue().get(ticketKey(ticketId));
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, AiQueueTicket.class);
        } catch (Exception e) {
            log.error("Failed to deserialize AiQueueTicket [{}]: {}", ticketId, e.getMessage());
            return null;
        }
    }

    private String serializeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new RuntimeException("Lỗi serialize JSON cho AiQueueTicket", e);
        }
    }

    private String ticketKey(String ticketId) {
        return TICKET_KEY_PREFIX + ticketId;
    }

    private String userActiveKey(UUID userId) {
        return USER_ACTIVE_KEY_PREFIX + userId + USER_ACTIVE_KEY_SUFFIX;
    }
}
