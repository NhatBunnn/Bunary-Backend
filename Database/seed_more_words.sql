-- Bổ sung kho từ điển Master Vocabulary Bank cho Bunary
-- Hơn 100 từ vựng cốt lõi chuyên ngành CNTT & Tiếng Anh giao tiếp chuẩn

INSERT INTO word_resources (word, term, ipa, part_of_speech, meaning, thumbnail, created_at)
VALUES
-- Lập trình & Kỹ nghệ phần mềm
('developer', 'developer', '/dɪˈvel.ə.pɚ/', 'noun', 'nhà phát triển phần mềm, lập trình viên', 'https://images.unsplash.com/photo-1534972195531-a756b1126f24?w=600', NOW()),
('programming', 'programming', '/ˈproʊ.ɡræm.ɪŋ/', 'noun', 'việc lập trình, viết mã cho máy tính', 'https://images.unsplash.com/photo-1515879218367-8466d910aaa4?w=600', NOW()),
('function', 'function', '/ˈfʌŋk.ʃən/', 'noun', 'hàm, khối mã thực hiện một nhiệm vụ cụ thể', 'https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=600', NOW()),
('variable', 'variable', '/ˈver.i.ə.bəl/', 'noun', 'biến số dùng để lưu trữ giá trị dữ liệu', 'https://images.unsplash.com/photo-1516116211227-bbc042978d30?w=600', NOW()),
('constant', 'constant', '/ˈkɑːn.stənt/', 'noun', 'hằng số, giá trị không đổi trong chương trình', 'https://images.unsplash.com/photo-1635070041078-e363dbe005cb?w=600', NOW()),
('interface', 'interface', '/ˈɪn.t̬ɚ.feɪs/', 'noun', 'giao diện hoặc bản thiết kế giao tiếp giữa các lớp/hệ thống', 'https://images.unsplash.com/photo-1581291518655-952384377304?w=600', NOW()),
('inheritance', 'inheritance', '/ɪnˈher.ɪ.təns/', 'noun', 'tính kế thừa trong lập trình hướng đối tượng OOP', 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=600', NOW()),
('polymorphism', 'polymorphism', '/ˌpɑː.liˈmɔːr.fɪ.zəm/', 'noun', 'tính đa hình trong lập trình hướng đối tượng', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=600', NOW()),
('encapsulation', 'encapsulation', '/ɪnˌkæp.səˈleɪ.ʃən/', 'noun', 'tính đóng gói, bảo vệ dữ liệu nội bộ của đối tượng', 'https://images.unsplash.com/photo-1550751827-4bd374c3f58b?w=600', NOW()),
('abstraction', 'abstraction', '/æbˈstræk.ʃən/', 'noun', 'tính trừu tượng, ẩn đi chi tiết cài đặt phức tạp', 'https://images.unsplash.com/photo-1541701494587-cb58502866ab?w=600', NOW()),
('iteration', 'iteration', '/ˌɪt̬.əˈreɪ.ʃən/', 'noun', 'sự lặp lại, một vòng lặp trong thuật toán', 'https://images.unsplash.com/photo-1509228468518-180dd4864904?w=600', NOW()),
('recursion', 'recursion', '/rɪˈkɝː.ʒən/', 'noun', 'sự đệ quy, hàm tự gọi lại chính nó', 'https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=600', NOW()),

-- Mạng & Hệ thống
('network', 'network', '/ˈnet.wɝːk/', 'noun', 'mạng lưới kết nối giữa các máy tính', 'https://images.unsplash.com/photo-1544197150-b99a580bb7a8?w=600', NOW()),
('protocol', 'protocol', '/ˈproʊ.t̬ə.kɑːl/', 'noun', 'giao thức truyền thông mạng (HTTP, TCP, IP)', 'https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=600', NOW()),
('request', 'request', '/rɪˈkwest/', 'noun', 'yêu cầu gửi từ máy khách (client) lên máy chủ', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),
('response', 'response', '/rɪˈspɑːns/', 'noun', 'phản hồi từ máy chủ trả về cho máy khách', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),
('client', 'client', '/ˈklaɪ.ənt/', 'noun', 'phía máy khách (trình duyệt, ứng dụng di động)', 'https://images.unsplash.com/photo-1498050108023-c5249f4df085?w=600', NOW()),
('server', 'server', '/ˈsɝː.vɚ/', 'noun', 'máy chủ cung cấp dịch vụ hoặc tài nguyên', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),
('endpoint', 'endpoint', '/ˈend.pɔɪnt/', 'noun', 'điểm cuối của API tiếp nhận yêu cầu mạng', 'https://images.unsplash.com/photo-1618401471353-b98afee0b2eb?w=600', NOW()),
('payload', 'payload', '/ˈpeɪ.loʊd/', 'noun', 'phần dữ liệu thực tế được vận chuyển trong request/response', 'https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?w=600', NOW()),

-- Bảo mật & Xác thực
('security', 'security', '/səˈkjʊr.ə.t̬i/', 'noun', 'an ninh, bảo mật hệ thống thông tin', 'https://images.unsplash.com/photo-1555949963-aa79dcee981c?w=600', NOW()),
('authentication', 'authentication', '/ɑːˌθen.t̬əˈkeɪ.ʃən/', 'noun', 'quá trình xác minh danh tính người dùng (đăng nhập)', 'https://images.unsplash.com/photo-1555949963-aa79dcee981c?w=600', NOW()),
('authorization', 'authorization', '/ˌɑː.θɚ.əˈzeɪ.ʃən/', 'noun', 'quá trình cấp quyền hạn truy cập tài nguyên (phân quyền)', 'https://images.unsplash.com/photo-1555949963-aa79dcee981c?w=600', NOW()),
('token', 'token', '/ˈtoʊ.kən/', 'noun', 'chuỗi mã hóa đại diện cho phiên xác thực (JWT Token)', 'https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=600', NOW()),
('encrypt', 'encrypt', '/ɪnˈkrɪpt/', 'verb', 'mã hóa dữ liệu để bảo vệ chống đọc trộm', 'https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=600', NOW()),
('decrypt', 'decrypt', '/diːˈkrɪpt/', 'verb', 'giải mã dữ liệu từ dạng mã hóa về ban đầu', 'https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=600', NOW()),
('vulnerability', 'vulnerability', '/ˌvʌl.nɚ.əˈbɪl.ə.t̬i/', 'noun', 'lỗ hổng bảo mật trong phần mềm hoặc phần cứng', 'https://images.unsplash.com/photo-1563986768609-322da13575f3?w=600', NOW()),

-- Cơ sở dữ liệu & Tối ưu
('query', 'query', '/ˈkwɪr.i/', 'noun', 'câu truy vấn dữ liệu từ cơ sở dữ liệu', 'https://images.unsplash.com/photo-1544383835-bda2bc66a55d?w=600', NOW()),
('index', 'index', '/ˈɪn.deks/', 'noun', 'chỉ mục giúp tăng tốc độ tìm kiếm dữ liệu (B-Tree)', 'https://images.unsplash.com/photo-1544383835-bda2bc66a55d?w=600', NOW()),
('transaction', 'transaction', '/trænˈzæk.ʃən/', 'noun', 'giao dịch cơ sở dữ liệu tuân thủ tính chất ACID', 'https://images.unsplash.com/photo-1559526324-4b87b5e36e44?w=600', NOW()),
('migration', 'migration', '/maɪˈɡreɪ.ʃən/', 'noun', 'quá trình chuyển dịch hoặc nâng cấp cấu trúc cơ sở dữ liệu', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=600', NOW()),
('cache', 'cache', '/kæʃ/', 'noun', 'bộ nhớ đệm tạm thời giúp truy xuất dữ liệu siêu tốc', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),
('buffer', 'buffer', '/ˈbʌf.ɚ/', 'noun', 'vùng đệm lưu trữ dữ liệu tạm thời trong bộ nhớ RAM', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=600', NOW()),
('replication', 'replication', '/ˌrep.lɪˈkeɪ.ʃən/', 'noun', 'sao chép đồng bộ dữ liệu giữa các máy chủ DB', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),

-- DevOps & Đám mây
('container', 'container', '/kənˈteɪ.nɚ/', 'noun', 'vùng chứa đóng gói ứng dụng độc lập (Docker Container)', 'https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?w=600', NOW()),
('cluster', 'cluster', '/ˈklʌs.tɚ/', 'noun', 'cụm nhiều máy chủ cùng phối hợp xử lý một tác vụ', 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=600', NOW()),
('pipeline', 'pipeline', '/ˈpaɪp.laɪn/', 'noun', 'chuỗi các bước tự động hóa CI/CD trong phát triển phần mềm', 'https://images.unsplash.com/photo-1618401471353-b98afee0b2eb?w=600', NOW()),
('continuous', 'continuous', '/kənˈtɪn.ju.əs/', 'adjective', 'liên tục, không ngừng nghỉ', 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=600', NOW()),
('integration', 'integration', '/ˌɪn.t̬əˈɡreɪ.ʃən/', 'noun', 'sự tích hợp mã nguồn hoặc các phân hệ với nhau', 'https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=600', NOW()),
('delivery', 'delivery', '/dɪˈlɪv.ɚ.i/', 'noun', 'sự chuyển giao phần mềm tới tay người dùng hoặc máy chủ thử nghiệm', 'https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?w=600', NOW()),

-- Quản lý dự án & Quy trình Agile
('milestone', 'milestone', '/ˈmaɪl.stoʊn/', 'noun', 'cột mốc quan trọng đánh dấu tiến độ hoàn thành dự án', 'https://images.unsplash.com/photo-1452626038306-9aae5e071dd3?w=600', NOW()),
('deadline', 'deadline', '/ˈded.laɪn/', 'noun', 'hạn chót phải hoàn thành công việc được giao', 'https://images.unsplash.com/photo-1508962914676-134849a727f0?w=600', NOW()),
('backlog', 'backlog', '/ˈbæk.lɑːɡ/', 'noun', 'danh sách các tính năng và nhiệm vụ đang tồn đọng cần làm', 'https://images.unsplash.com/photo-1484480974693-6ca0a78fb36b?w=600', NOW()),
('sprint', 'sprint', '/sprɪnt/', 'noun', 'chu kỳ phát triển ngắn từ 1 đến 4 tuần trong Scrum', 'https://images.unsplash.com/photo-1552664730-d307ca884978?w=600', NOW()),
('standup', 'standup', '/ˈstænd.ʌp/', 'noun', 'cuộc họp ngắn 15 phút hàng ngày để cập nhật tiến độ công việc', 'https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=600', NOW()),
('retrospective', 'retrospective', '/ˌret.rəˈspek.tɪv/', 'noun', 'buổi họp nhìn nhận và rút kinh nghiệm sau mỗi Sprint', 'https://images.unsplash.com/photo-1517048676732-d65bc937f952?w=600', NOW()),

-- Tiếng Anh đời sống & Giao tiếp thông dụng
('enthusiasm', 'enthusiasm', '/ɪnˈθuː.zi.æz.əm/', 'noun', 'sự nhiệt tình, hăng hái và say mê', 'https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=600', NOW()),
('dedication', 'dedication', '/ˌded.əˈkeɪ.ʃən/', 'noun', 'sự cống hiến, tận tụy hết mình vì mục tiêu', 'https://images.unsplash.com/photo-1452626038306-9aae5e071dd3?w=600', NOW()),
('perseverance', 'perseverance', '/ˌpɝː.səˈvɪr.əns/', 'noun', 'tính kiên nhẫn, kiên trì vượt qua khó khăn', 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=600', NOW()),
('opportunity', 'opportunity', '/ˌɑː.pɚˈtuː.nə.t̬i/', 'noun', 'cơ hội, thời cơ thuận lợi', 'https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?w=600', NOW()),
('perspective', 'perspective', '/pɚˈspek.tɪv/', 'noun', 'góc nhìn, quan điểm cá nhân về một vấn đề', 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=600', NOW()),
('productivity', 'productivity', '/ˌproʊ.dʌkˈtɪv.ə.t̬i/', 'noun', 'năng suất và hiệu quả làm việc', 'https://images.unsplash.com/photo-1484480974693-6ca0a78fb36b?w=600', NOW()),
('achievement', 'achievement', '/əˈtʃiːv.mənt/', 'noun', 'thành tựu, kết quả tốt đẹp đạt được sau nỗ lực', 'https://images.unsplash.com/photo-1552664730-d307ca884978?w=600', NOW()),
('inspiration', 'inspiration', '/ˌɪn.spəˈreɪ.ʃən/', 'noun', 'nguồn cảm hứng sáng tạo mạnh mẽ', 'https://images.unsplash.com/photo-1507668077129-56e32842fceb?w=600', NOW())
ON DUPLICATE KEY UPDATE 
    term = VALUES(term),
    ipa = VALUES(ipa),
    part_of_speech = VALUES(part_of_speech),
    meaning = VALUES(meaning),
    thumbnail = VALUES(thumbnail);

