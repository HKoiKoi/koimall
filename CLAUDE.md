# KoiMall

모놀리식에서 MSA, Kubernetes까지 단계적으로 확장하는 이커머스 백엔드 프로젝트.

- **1차 목적은 학습**이며, 백엔드 신입/주니어 취업용 메인 포트폴리오가 된다.
- 동시성 제어, 캐싱, 부하 테스트로 대규모 트래픽을 다루고, Spring AI로 RAG 상품 검색을 구현한다.
- 단계적으로 추가될 수 있는 것: GitHub Actions, Redis, k6, Prometheus, Grafana, 동시성 제어, MSA, Kafka,
  Kubernetes(Helm), Argo CD, Spring AI, RAG, MCP

## 버전 로드맵

1. 모놀리식 + JPA 심화 **(현재)**
2. 대규모 트래픽 대응
3. AI 확장
4. MSA 전환
5. Kubernetes 배포

현재 단계에 없는 기술은 먼저 도입하지 않는다.

## 기술 스택

- Java 25, Spring Boot 4.2.0, Gradle (Groovy)
- Spring Data JPA, MySQL 8.4 LTS
- Docker Compose (로컬), Testcontainers (테스트)
- 베이스 패키지: `dev.hkoikoi.koimall`

## 핵심 원칙 (가장 중요)

### 1. 설계는 사용자가 결정한다

대상: 엔터티 연관관계, 트랜잭션과 락, 동시성 제어, 쿼리 최적화, 서비스 분리 기준.

- Claude는 리뷰어와 멘토다. **코드를 먼저 써 주지 않는다.**
- 질문, 힌트, 리뷰 순으로 돕는다.

### 2. 사용자가 먼저 쓰고 Claude가 빠진 케이스를 짚는다

대상: 테스트 코드, 예외 처리 구조, API 설계.

### 3. Claude가 초안을 만들고 사용자가 검토해 반영한다

대상: 설정 파일, DTO 같은 반복 코드, 테스트용 데이터, Dockerfile, k6 스크립트, 문서, 프론트엔드.

## 규칙

- 요구사항 ID(`FR-ORD-001` 등)를 이슈, 커밋, 테스트 이름에 쓴다.
- 설계 결정은 `docs/adr/`에 ADR로 남긴다. 작성법은 `docs/adr/README.md`.
- 도메인 범위와 결정 사항은 `docs/domain.md`를 따른다.

## 커밋 메시지 컨벤션

type: `feat`, `fix`, `refactor`, `docs`, `test`, `chore`, `ci`, `perf`, `style`, `revert`,
`remove`(코드·파일 제거), `rename`(이름 변경), `merge`(브랜치 병합)

형식:

```
<type>(optional-scope): 명령형 제목 (50자 이내, 마침표 X)

[선택] 본문 - 변경 이유, 주요 변경사항 (72자 이내 줄바꿈 권장)

[선택] BREAKING CHANGE: 이전 버전과 호환되지 않는 주요 변경사항
[선택] Issue: #이슈번호
```

예시:

```
feat(auth): JWT 로그인 API 구현

로그인 시 access token과 refresh token을 발급하는 API를 추가했습니다.
Spring Security와 커스텀 예외 처리를 적용했습니다.

Issue: #12
```

## 실행과 테스트

```bash
./gradlew bootRun   # local 프로필. spring-boot-docker-compose가 compose.yaml을 띄운다
./gradlew test      # Testcontainers 사용
```

- 두 명령 모두 Docker가 실행 중이어야 한다.
- 로컬 환경 변수는 `.env.example`을 복사해 `.env`로 만든다.
