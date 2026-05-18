비동기 기반 지능형 RAG 검색 시스템 (사내 지식 자산화)

> 외부 데이터 유출을 원천 차단하는 온프레미스(On-premise) 환경에서, 파편화된 사내 비정형 문서를 쉽게 탐색할 수 있도록 돕는 대화형 RAG 검색 백엔드 시스템입니다.

프로젝트 배경 및 목표
* 보안 환경 구축: 기업 내부 문서를 다루기 위해 외부 API(OpenAI 등) 의존성을 배제하고, 로컬 LLM 환경을 구축하여 데이터 유출 리스크를 차단했습니다.
* 검색 편의성 증대: 단순 키워드 검색의 한계를 넘어, 문서의 문맥을 이해하고 자연어로 답변하는 대화형 질의응답(RAG) 인터페이스를 제공합니다.
* 고가용성 아키텍처: 대용량 문서 업로드 시 발생하는 서버 병목 현상을 방지하기 위해 비동기 메시지 큐 아키텍처를 도입했습니다.

기술 스택 (Tech Stack)
* Backend: Java 21, Spring Boot 3.x, Spring AI
* AI & LLM: Ollama, Llama 3.1
* Database: PostgreSQL, pgvector (HNSW Indexing)
* Message Queue: Redis Stream
* Document Parsing: Apache Tika, Tesseract OCR
* Infrastructure: Docker (WSL2)

시스템 아키텍처 (System Architecture)
시스템은 성능과 안정성을 위해 비동기 문서 적재 파이프라인과 실시간 RAG 질의응답 파이프라인으로 분리되어 동작합니다.

1. 문서 벡터화 (비동기): `업로드 API -> Redis Stream(Queue) -> AI Worker(Tika 파싱 & 정규식 정제) -> pgvector 저장`
2. 지식 검색 (동기): `사용자 질의 -> 질문 벡터화(Spring AI) -> 유사 문서 검색(pgvector) -> 프롬프트 주입 -> 로컬 LLM(Ollama) 추론 및 응답`

* 핵심 기술 결정 및 트러블슈팅 (Troubleshooting)

1. Redis Stream을 활용한 대용량 문서 처리 병목 해결
* Problem: 수십 MB의 문서를 파싱하고 임베딩하는 과정을 동기(Sync)로 처리할 경우, 톰캣 스레드가 고갈되어 전체 서비스(검색 API 등) 장애로 전파되는 위협 확인.
* Solution: 파일 저장(Producer)과 AI 분석(Consumer)을 **Redis Stream**을 통해 비동기로 분리. `XREADGROUP`을 통해 다중 Worker가 작업을 병렬로 처리하도록 구성하고, `ACK`를 통해 예외 발생 시 데이터 유실을 원천 차단.

2. OCR 파라미터 튜닝 및 정규식을 통한 임베딩 오염 방지
* Problem: 초기 설계 시 Apache Tika를 기본 파서로 도입했으나, 스캔 문서(이미지 기반 PDF)의 텍스트를 추출하지 못하는 한계 발생. 이를 해결하기 위해 Tesseract OCR을 연동했으나, 표 구조 문서의 레이아웃이 붕괴되며 문맥이 단절되고 특수문자 노이즈가 임베딩을 오염시킴.
* Solution: Tesseract의 PSM(Page Segmentation Mode)을 6으로 튜닝하여 표 내부의 텍스트가 흩어지지 않게 강제함. 또한 `[^가-힣a-zA-Z0-9\s.,!?]` 형태의 커스텀 정규식(Regex) 필터를 구축하여 노이즈 문자를 제거하고 AI 학습에 최적화된 클린 데이터 베이스 확보.

3. 프롬프트 튜닝을 통한 로컬 LLM 보수성 극복
* Problem: 보안을 위해 채택한 로컬 LLM(Llama 3.1)의 강력한 환각 방지 가드레일로 인해, 문서에 명시된 내용의 '반대 개념'을 묻는 질문에 추론을 거부하는 현상 발생 (검색 실효성 저하).
* Solution: System Prompt 튜닝을 통해 단순 논리 유추를 예외적으로 허용하되, 반드시 해당 유추의 근거가 된 원본 문서(Context)를 명시하도록 안전장치를 추가하여 유연성과 신뢰성의 균형을 확보함.

시작하기 (Getting Started)
* Docker & Docker Compose (PostgreSQL, Redis 구동용)
* Ollama & Llama 3.1 모델 로컬 설치 필요
* Tesseract OCR 로컬 설치 (`tesseract-ocr`, `tesseract-ocr-kor`)

### Run
```bash
# 1. 인프라 컨테이너 실행
docker-compose up -d

# 2. 로컬 LLM 모델 다운로드 및 실행
ollama run llama3.1

# 3. Spring Boot 애플리케이션 실행
./gradlew bootRun
