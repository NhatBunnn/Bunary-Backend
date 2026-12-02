package com.bunary.vocab.chat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.bunary.vocab.chat.model.Conversation;

public interface ConversationRepository extends MongoRepository<Conversation, String> {

    Optional<Conversation> findByDirectKey(String directKey);

    List<Conversation> findByParticipantIdsContainingOrderByLastMessageAtDesc(String userId);
}
