# Uber-like GPS System

Leia em [Inglês](README.md)

Um projeto de estudo com Spring Boot: dispositivos enviam pings de GPS via HTTP, os pings passam pelo
Kafka e um consumidor salva tudo no MongoDB. Depois dá para consultar o histórico de um dispositivo
ou descobrir quem está perto de um ponto.

## Funcionalidades

- Endpoint `POST` que publica um ping de localização no Kafka
- `@KafkaListener` (em lote) que bufferiza os pings e grava em massa no MongoDB a cada 5s
- Histórico paginado por dispositivo
- Busca `/nearby` usando índice geoespacial do MongoDB
- Criação automática do tópico na inicialização com um bean `NewTopic`

## Por que foi construído assim

**Entrega at-least-once.** O auto-commit está desligado e o listener roda com `ack-mode=manual`. O
`Acknowledgment` só é confirmado depois que os pings realmente chegam ao MongoDB. Confirmar na
chegada seria at-most-once: uma queda entre o poll e a gravação perde pings silenciosamente. Um ping
duplicado é inofensivo, um perdido não é.

**Consolidar em vez de gravar cada ping.** Os pings vão para um `ConcurrentHashMap` indexado por
`deviceId`, guardando só o mais novo de cada dispositivo, e um flush agendado grava tudo em massa a
cada 5s. Uma frota que reporta a cada segundo só precisa da última posição para a pergunta "onde está
todo mundo agora" — isso reduz o volume de escrita e transforma N idas ao banco em uma só.

**Três índices, cada um com sua função.** Um composto `{deviceId: 1, timestamp: -1}` atende o
histórico já ordenado; um `2dsphere` em `coordinates` atende o `/nearby`; um TTL em `timestamp`
expira os pings após 7 dias, sem job de limpeza. A agregação do `/nearby` faz o filtro geográfico
*primeiro* — é o predicado mais seletivo, então todos os estágios seguintes trabalham sobre um
conjunto pequeno.

**Tratamento de falhas.** Um flush que falha volta para o buffer e devolve os acks, então os offsets
são reprocessados em vez de descartados. O buffer é limitado a 50 mil dispositivos para que uma queda
longa do Mongo não encha a heap. O `ErrorHandlingDeserializer` mais a revalidação no consumidor fazem
com que pings malformados sejam ignorados, sem travar a partição. O `@PreDestroy` faz um flush final
no desligamento.

## Tecnologias

- Java 17
- Spring Boot 4.1.0
- Spring for Apache Kafka
- Spring Data MongoDB
- Spring Web (MVC) + Validation
- Lombok
- Maven

## Pré-requisitos

- JDK 17
- Docker (sobe Kafka, ZooKeeper e MongoDB pelo `docker-compose`)

## Começando

1. Crie seu arquivo `.env`:

   ```bash
   cp .env.example .env
   ```

   Defina pelo menos a `MONGO_PASSWORD` e use a mesma senha dentro da `MONGODB_URI`.

2. Suba a infraestrutura:

   ```bash
   docker compose up -d
   ```

3. Rode a aplicação:

   ```bash
   ./mvnw spring-boot:run
   ```

   No Windows: `mvnw.cmd spring-boot:run`

   A aplicação sobe em `http://localhost:8020`.

## Uso

Envie um ping:

```bash
curl -X POST http://localhost:8020/api/location/ping \
  -H 'Content-Type: application/json' \
  -d '{"deviceId":"driver-1","latitude":-23.5505,"longitude":-46.6333}'
```

Espere uns 5 segundos (o consumidor grava em lotes) e consulte de volta:

```bash
# histórico de um dispositivo
curl 'http://localhost:8020/api/location/device/driver-1'

# dispositivos num raio de 5 km, vistos nos últimos 10 minutos
curl 'http://localhost:8020/api/location/nearby?lat=-23.5505&lon=-46.6333&radiusKm=5&withinMinutes=10'
```

## Estrutura do projeto

```
src/main/java/com/muller/uber_like_gps_system/
├── UberGpsSystemApplication.java     # classe principal
├── config/KafkaTopicConfig.java      # declara o tópico "device-locations"
├── controller/LocationController.java  # endpoints REST
├── dto/SendLocationDTO.java          # corpo da requisição
├── exception/GlobalExceptionHandler.java  # respostas de erro
├── model/DeviceLocation.java         # documento Mongo + índices
├── repository/                       # consultas, incluindo a agregação do /nearby
└── service/
    ├── LocationProducerService.java  # envia os pings ao Kafka
    ├── LocationConsumerService.java  # consome e salva no MongoDB
    └── LocationQueryService.java     # lado de leitura
```

## Configuração

Definida no `.env` (veja o `.env.example`):

| Variável | Padrão |
|---|---|
| `SPRING_PORT` | `8020` |
| `MONGODB_URI` | `mongodb://gps:gps@localhost:27017/gps?authSource=admin` |
| `KAFKA_SERVER_URL` | `localhost:9092` |
| `KAFKA_CONSUMER_GROUP_ID` | `gps-group` |
| `KAFKA_TOPIC` | `device-locations` |
| `KAFKA_PARTITIONS` | `3` |

Os ajustes do Kafka ficam em `src/main/resources/application.properties` (listener em lote, ack
manual, até 500 registros por poll).

## Testes

```bash
./mvnw test      # Windows: mvnw.cmd test
```

A cobertura ainda é pequena — um teste de carga de contexto e um teste do DTO. O container do
MongoDB precisa estar rodando.

## Situação

Projeto pessoal de estudo, não está pronto para produção: sem autenticação, sem rate limiting, sem CI
e o buffer do consumidor vive em memória.

Repositório: [Viinicius-Muller/uber-like-gps-system](https://github.com/Viinicius-Muller/uber-like-gps-system)
