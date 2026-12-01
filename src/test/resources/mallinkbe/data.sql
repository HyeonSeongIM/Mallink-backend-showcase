-- ============================================
-- Mall
-- ============================================
INSERT INTO mall (id, name, link, status, created_at, updated_at) VALUES
                                                                      (1, '무신사', 'https://www.musinsa.com', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                      (2, '29CM',  'https://www.29cm.co.kr',  'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ============================================
-- Features (canonical)
-- id 1~10 : 기존 시드 (products_feature가 참조 중이므로 변경 금지)
-- id 11~  : canonical 전체 목록
-- ============================================

-- 기존 시드
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (1,  '놈코어', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (2,  '쿨링',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (3,  '편안',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (4,  '미니멀', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (5,  '캐주얼', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (6,  '데일리', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (7,  '연청',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (8,  '와이드', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (9,  '슬림핏', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (10, '페미닌', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 스타일 / 무드
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (11, '클래식',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (12, '모던',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (13, '빈티지',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (14, '레트로',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (15, '로맨틱',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (16, '러블리',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (17, '시크',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (18, '스트릿',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (19, '스포티',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (20, '아메카지', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (21, '프레피',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (22, '보헤미안', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (23, '매니시',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (24, '댄디',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (25, '워크웨어', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (26, '밀리터리', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (27, '유니크',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 핏 / 실루엣
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (28, '오버핏',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (29, '세미오버핏', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (30, '레귤러핏',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (31, '루즈핏',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (32, '크롭',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (33, '하이웨스트', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (34, 'A라인',      'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (35, 'H라인',      'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (36, '플레어',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (37, '테이퍼드',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (38, '언밸런스',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 기장
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (39, '숏',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (40, '미디', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (41, '롱',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (42, '맥시', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 색감 / 톤
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (43, '모노톤',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (44, '뉴트럴톤', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (45, '파스텔톤', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (46, '비비드',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (47, '어스톤',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (48, '딥톤',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (49, '톤온톤',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (50, '무채색',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 소재감 / 질감
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (51, '소프트',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (52, '도톰',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (53, '경량',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (54, '시스루',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (55, '광택',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (56, '매트',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (57, '하늘하늘', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (58, '탄탄',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (59, '신축성',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (60, '기모',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (61, '린넨감',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (62, '쫀쫀',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 패턴 / 디테일
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (63, '무지',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (64, '스트라이프', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (65, '체크',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (66, '플로럴',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (67, '도트',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (68, '그래픽',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (69, '로고',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (70, '자수',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (71, '레이스',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (72, '프릴',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (73, '셔링',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (74, '플리츠',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (75, '슬릿',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (76, '빅카라',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (77, '퍼프소매',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 계절 / 기능
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (78, '사계절',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (79, '간절기',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (80, '보온',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (81, '방수',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (82, '방풍',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (83, '통기성',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (84, '구김방지', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 상황 / 용도
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (85, '오피스',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (86, '하객룩',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (87, '데이트룩', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (88, '여행룩',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (89, '홈웨어',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (90, '운동복',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (91, '캠퍼스룩', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 인상
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (92, '청순',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (93, '러프',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (94, '과감',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (95, '단정',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (96, '고급스러움', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (97, '발랄',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (98, '차분',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 계절
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (99,  '봄',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (100, '여름', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (101, '가을', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (102, '겨울', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 소재
INSERT INTO features (id, feature, status, created_at, updated_at) VALUES
                                                                       (103, '니트',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (104, '레더',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (105, '스웨이드', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (106, '코듀로이', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (107, '울',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (108, '캐시미어', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (109, '트위드',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (110, '새틴',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (111, '벨벳',     'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (112, '나일론',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (113, '시어서커', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (114, '퍼',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                       (115, '면',       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ============================================
-- Products
-- ============================================
INSERT INTO products (id, mall_id, price, name, image_url, product_link, category, cloth_type, status, created_at, updated_at) VALUES
                                                                                                                            (1, 1, 59000,  '무지 와이드 데님 팬츠', 'https://img.test/1.jpg', 'https://www.musinsa.com/products/1', 'BOTTOM', 'JEANS',    'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                                                            (2, 1, 42000,  '스탠다드 연청 데님',    'https://img.test/2.jpg', 'https://www.musinsa.com/products/2', 'BOTTOM', 'JEANS',    'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                                                            (3, 2, 78000,  '미니멀 스트레이트 진',  'https://img.test/3.jpg', 'https://www.29cm.co.kr/products/3',  'BOTTOM', 'JEANS',    'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                                                            (4, 2, 65000,  '슬림 스키니 데님',      'https://img.test/4.jpg', 'https://www.29cm.co.kr/products/4',  'BOTTOM', 'JEANS',    'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                                                            (5, 1, 35000,  '베이직 후드 티셔츠',    'https://img.test/5.jpg', 'https://www.musinsa.com/products/5', 'TOP',    'HOODIE',   'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                                                            (6, 2, 120000, '레더 자켓',             'https://img.test/6.jpg', 'https://www.29cm.co.kr/products/6',  'OUTER',  'LEATHER_JACKET', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ============================================
-- Product - Feature 매핑
-- ============================================
INSERT INTO products_feature (id, product_id, feature_id, status, created_at, updated_at) VALUES
-- 상품1: 4개 매칭 (1순위)
(1, 1, 1, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 1, 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 1, 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 1, 4, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 1, 8, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
-- 상품2: 2개 매칭 (2순위)
(6, 2, 1, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(7, 2, 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(8, 2, 7, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
-- 상품3: 1개 매칭 (3순위)
(9,  3, 4, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(10, 3, 6, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
-- 상품4: 0개 매칭 (제외)
(11, 4, 9,  'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(12, 4, 10, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
-- 상품5, 6: category 필터로 제외
(13, 5, 1, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(14, 5, 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(15, 6, 4, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);