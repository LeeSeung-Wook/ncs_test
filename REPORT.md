# 상품-구매 도메인 연동 및 보상 트랜잭션 실습 보고서

## 1. 구현 개요

본 프로그램은 MSA 환경에서 상품(Product) 도메인과 구매(Order) 도메인을 분리하여 구현한 실습 예제이다. Product Service는 상품 정보와 재고를 관리하고, Order Service는 사용자의 구매 요청을 처리한다. Order Service는 REST Client 역할의 Java `HttpClient`를 사용하여 Product Service의 재고 감소 API를 호출한다.

## 2. Product Service

Product Service는 상품 ID, 상품명, 재고 수량을 관리한다. 주요 API는 다음과 같다.

- `GET /products`: 전체 상품 조회
- `GET /products/{id}`: 단일 상품 조회
- `POST /products/{id}/decrease-stock`: 재고 감소
- `POST /products/{id}/increase-stock`: 보상 트랜잭션용 재고 복구
- `POST /products/{id}/stock`: 테스트용 재고 설정

재고가 부족한 경우 `409 Conflict` 응답을 반환하여 구매 도메인이 실패 상황을 인식할 수 있도록 하였다.

## 3. Order Service

Order Service는 사용자의 상품 ID와 수량을 입력받아 구매 요청을 처리한다. 구매 요청이 들어오면 먼저 주문 상태를 `PENDING`으로 생성하고, Product Service의 재고 감소 API를 호출한다. 재고 감소가 성공하면 주문 상태를 `COMPLETED`로 변경한다.

재고 감소 API 호출이 실패하면 주문 상태를 `FAILED`로 변경하고 알림 데이터를 기록한다. 또한 재고 감소 이후 주문 처리 단계에서 장애가 발생하는 상황을 `simulateFailureAfterStockDecrease` 값으로 시뮬레이션할 수 있으며, 이때는 Product Service의 재고 복구 API를 호출하여 보상 트랜잭션을 수행한다.

## 4. 보상 트랜잭션 설계

분산 환경에서는 여러 서비스의 데이터베이스를 하나의 로컬 트랜잭션처럼 묶기 어렵다. 따라서 한 단계가 실패했을 때 이미 성공한 이전 작업을 반대 작업으로 되돌리는 보상 트랜잭션이 필요하다.

본 예제의 보상 트랜잭션 흐름은 다음과 같다.

1. Order Service가 주문을 `PENDING` 상태로 생성한다.
2. Product Service에 재고 감소를 요청한다.
3. 재고 감소 실패 시 주문을 `FAILED`로 변경하고 알림을 기록한다.
4. 재고 감소 후 주문 처리 장애가 발생하면 Product Service의 재고 복구 API를 호출한다.
5. 주문을 `FAILED`로 변경하고 보상 처리 결과를 알림에 기록한다.

## 5. 테스트 시나리오

통합 테스트는 `IntegrationTest`에서 실행한다.

- 정상 구매: 재고가 충분한 상품을 구매하면 주문이 `COMPLETED`가 되고 재고가 감소한다.
- 재고 부족 실패: 재고보다 많은 수량을 구매하면 주문이 `FAILED`가 되고 재고는 그대로 유지된다.
- 보상 트랜잭션: 재고 감소 후 주문 처리 실패를 시뮬레이션하면 재고 복구 API가 호출되고 주문은 `FAILED`가 된다.

## 6. 설계 결정 사항

- 외부 라이브러리 없이 JDK 표준 `HttpServer`와 `HttpClient`를 사용하였다.
- Product와 Order를 별도 서비스 클래스로 분리하여 MSA 연동 구조를 표현하였다.
- 재고 부족은 예외 상황으로 처리하고, HTTP `409 Conflict`로 응답하였다.
- 보상 트랜잭션은 재고 복구와 주문 실패 상태 변경, 알림 기록으로 구현하였다.
