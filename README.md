# 완료 사진

https://torch-foe-b7b.notion.site/35e092be461080d4ae7cf4de50882d33?source=copy_link

# Product-Order MSA Practice

상품(Product) 도메인과 구매(Order) 도메인을 분리한 MSA 실습 예제입니다.
외부 라이브러리 없이 JDK 21 표준 기능만 사용합니다.

## 구성

- Product Service: `http://localhost:8085`
- Order Service: `http://localhost:8086`
- Order Service는 Java `HttpClient`를 REST Client로 사용하여 Product Service의 재고 감소 API를 호출합니다.
- 재고 감소 실패 또는 주문 처리 실패 시 Order Service에서 보상 트랜잭션을 수행합니다.

## 컴파일

```powershell
cd C:\Users\G\Desktop\msa-product-order-practice
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src\main\java,src\test\java -Filter *.java | ForEach-Object FullName)
```

## 통합 테스트 실행

```powershell
java -cp out com.example.msa.test.IntegrationTest
```

## 로컬 실행

두 서비스를 한 번에 실행합니다.

```powershell
java -cp out com.example.msa.LocalMsaApplication
```

개별 실행도 가능합니다.

```powershell
java -cp out com.example.msa.product.ProductService 8085
java -cp out com.example.msa.order.OrderService 8086 http://localhost:8085
```

## API 예시

상품 목록 조회:

```powershell
Invoke-RestMethod -Method GET http://localhost:8085/products
```

정상 구매:

```powershell
Invoke-RestMethod -Method POST http://localhost:8086/orders `
  -ContentType "application/json" `
  -Body '{"productId":1,"quantity":2}'
```

재고 부족 구매 실패:

```powershell
Invoke-RestMethod -Method POST http://localhost:8086/orders `
  -ContentType "application/json" `
  -Body '{"productId":3,"quantity":1}'
```

보상 트랜잭션 시뮬레이션:

```powershell
Invoke-RestMethod -Method POST http://localhost:8086/orders `
  -ContentType "application/json" `
  -Body '{"productId":1,"quantity":1,"simulateFailureAfterStockDecrease":true}'
```
