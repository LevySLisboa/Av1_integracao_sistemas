# Serviço de notificações e auditoria

Segundo sistema do projeto. Recebe os eventos da API de provas (por **HTTP** ou **Kafka**), guarda a
**trilha de auditoria** e gera as **notificações** dos alunos. Tem banco e API próprios.
A documentação completa está no [README da raiz](../README.md).

```bash
cp .env.example .env     # preencha (JWT_SECRET e INTERNAL_API_KEY iguais aos da API de provas)
./mvnw spring-boot:run   # http://localhost:8082
```
