# KoiMall

모놀리식에서 시작해 AI, MSA, Kubernetes까지 단계적으로 확장하는 이커머스 백엔드 프로젝트입니다.

각 단계에서 문제를 직접 겪고 해결책을 비교해 고른 이유를 기록하는 것을 목표로 합니다.

## 로드맵

| 버전 | 단계                | 주요 주제                                                      | 상태    |
| ---- | ------------------- | -------------------------------------------------------------- | ------- |
| v1   | 모놀리식 + JPA 심화 | 도메인 모델링, 연관관계, 트랜잭션, 쿼리 최적화, GitHub Actions | 진행 중 |
| v2   | 대규모 트래픽 대응  | 동시성 제어, Redis 캐싱 · 장바구니, k6, Prometheus, Grafana    | 예정    |
| v3   | AI 확장             | Spring AI, RAG 상품 검색, MCP                                  | 예정    |
| v4   | MSA 전환            | 서비스 분리, Kafka                                             | 예정    |
| v5   | Kubernetes 배포     | Helm, Argo CD                                                  | 예정    |

## 기술 스택

현재 사용 중인 기술만 적습니다.

- Java 25, Spring Boot 4.2.0, Gradle (Groovy)
- Spring Data JPA, MySQL 8.4 LTS
- Docker Compose (로컬), Testcontainers (테스트)

## 시작하기

### 준비물

- JDK 25
- Docker

### 실행

```bash
cp .env.example .env   # MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD 값을 채웁니다
./gradlew bootRun
```

`local` 프로필로 실행되며, MySQL 컨테이너는 `compose.yaml`로 자동 기동됩니다.

### 테스트

```bash
./gradlew test
```

Testcontainers가 MySQL 컨테이너를 띄우므로 Docker가 실행 중이어야 합니다.

## 문서

- [도메인 범위와 결정 사항](docs/domain.md)
- [기능 요구사항](docs/functional-requirements.md)
- [오류 코드](docs/error-codes.md)
- [설계 결정 기록 (ADR)](docs/adr/README.md)

## 개발 규칙

- 요구사항 ID(`FR-ORD-001` 형식)를 이슈, 커밋, 테스트 이름에 씁니다.
- 설계 결정은 ADR로 남깁니다.
- 커밋 메시지는 `<type>(scope): 제목` 형식을 따릅니다.
