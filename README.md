# 第 02 周 · 任务台基础脚手架

基于 Spring Boot 3、Java 21 和 Maven 的内存任务管理项目。首页支持新增、查看、编辑、删除、状态筛选和进度统计。

## 启动与验收

准备 Java 21 和 Maven，在项目根目录执行以下命令。

```powershell
mvn clean verify
java -jar target/week-01-0.0.1-SNAPSHOT.jar
```

启动后可打开 [任务台](http://localhost:8080/)、[Swagger UI](http://localhost:8080/swagger-ui.html) 或 [OpenAPI JSON](http://localhost:8080/v3/api-docs)。也可以用 `mvn spring-boot:run` 直接启动。

默认加载 5 条演示任务。任务保存在 JVM 内存中，重启后会重新加载演示数据。设置 `TASKS_SEED_DEMO=false` 可以从空列表启动，设置 `PORT` 可以更改默认的 8080 端口。配置位于 `src/main/resources/application.yml`。

## REST API

以下接口用于本地演示，访问时无需认证。

| 方法 | 路径 | 成功 | 常见错误 |
| --- | --- | --- | --- |
| GET | `/api/tasks` | `200 OK`，`data` 为按 ID 倒序排列的任务数组，空列表为 `[]` | — |
| GET | `/api/tasks/{id}` | `200 OK`，返回任务详情 | `400`、`404` |
| POST | `/api/tasks` | `201 Created`，返回新任务，`Location` 指向详情地址 | `400`、`415` |
| PUT | `/api/tasks/{id}` | `200 OK`，返回完整更新后的任务 | `400`、`404`、`415` |
| DELETE | `/api/tasks/{id}` | `204 No Content`，响应体为空 | `400`、`404` |

路径参数 `id` 是整数。POST 和 PUT 接受 `application/json`。两者使用相同的请求字段。

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| `title` | 字符串 | 必填，非空白，最多 80 字 |
| `description` | 字符串 | 可选，最多 500 字。省略或传 `null` 时保存为空字符串 |
| `status` | 字符串 | 必填，值为 `TODO`、`IN_PROGRESS` 或 `DONE` |

JSON 响应包含 `code`、`message`、`data` 和 `errors`。成功时 `code` 为 `OK`，`errors` 为空对象。以下是创建任务的返回示例，时间字段为 UTC ISO 8601 字符串。

```json
{
  "code": "OK",
  "message": "请求成功",
  "data": {
    "id": 6,
    "title": "Prepare demo",
    "description": "Review the endpoints",
    "status": "TODO",
    "createdAt": "2026-11-22T12:00:00Z",
    "updatedAt": "2026-11-22T12:00:00Z"
  },
  "errors": {}
}
```

错误响应使用 `application/json`，`data` 为 `null`，`errors` 按字段名提供校验消息。

| `code` | HTTP 状态 | 含义 |
| --- | --- | --- |
| `VALIDATION_FAILED` | 400 | DTO 字段校验失败 |
| `INVALID_REQUEST_BODY` | 400 | 缺少请求体、JSON 格式错误或字段值无法解析 |
| `INVALID_PARAMETER` | 400 | 路径参数或其他请求参数无法转换为目标类型 |
| `TASK_NOT_FOUND` | 404 | 指定的任务不存在 |
| `REQUEST_REJECTED` | 如 404、405、415 | Spring MVC 拒绝请求，状态码取决于具体原因 |
| `INTERNAL_ERROR` | 5xx | 服务端处理请求失败 |

```json
{
  "code": "VALIDATION_FAILED",
  "message": "请检查请求字段",
  "data": null,
  "errors": { "title": "请输入任务名称" }
}
```

### PowerShell 接口演示

```powershell
$base = 'http://localhost:8080'
curl.exe -i "$base/api/tasks"

$body = @{ title = 'Prepare demo'; description = 'Review the endpoints'; status = 'TODO' } | ConvertTo-Json -Compress
$task = $body | curl.exe --fail-with-body -sS -X POST "$base/api/tasks" -H 'Content-Type: application/json' --data-binary '@-' | ConvertFrom-Json
$url = "$base/api/tasks/$($task.data.id)"

curl.exe -i $url
$updated = @{ title = 'Demo ready'; description = 'REST flow verified'; status = 'DONE' } | ConvertTo-Json -Compress
$updated | curl.exe -i -X PUT $url -H 'Content-Type: application/json' --data-binary '@-'
curl.exe -i -X DELETE $url
curl.exe -i $url  # 应返回 404

$invalid = @{ title = ' '; status = 'TODO' } | ConvertTo-Json -Compress
$invalid | curl.exe -i -X POST "$base/api/tasks" -H 'Content-Type: application/json' --data-binary '@-'
```

## 项目结构

- `src/main/java/com/example/week01/common/api/` 提供 `ApiResponse`、错误码、`BusinessException` 和全局异常处理。
- `task/controller/TaskController.java` 处理 HTTP 路由，使用 `@Valid` 触发校验，并提供 OpenAPI 接口说明。
- `task/service/TaskService.java` 管理内存任务、ID、状态和时间戳，通过构造器注入到 Controller。
- `task/TaskRequest`、`task/TaskResponse` 定义 JSON 数据结构。
- `task/TaskProperties` 通过 `@ConfigurationProperties` 绑定 YAML 中的演示数据开关。
- `static/` 包含由 Spring Boot 直接提供的页面、样式和脚本。
- `src/test/java/com/example/week01/TaskApiTest.java` 使用 JUnit 5 和 MockMvc 覆盖首页、CRUD、校验、错误响应和 Swagger 文档。
- `.github/workflows/maven.yml` 在 `main` 更新或收到 Pull Request 时执行 Maven 构建和测试。

## 团队基线与个人验收

- 团队以 `main` 为集成分支，以 `week-02` 标签定位 `scaffold-v1`。后续从 `main` 创建功能分支，经 Pull Request 和 `Maven Verify` 检查合并。
- 每位成员运行 `mvn clean verify`，在 Swagger UI 演示正常创建、提交空白标题时的 `400` 和查询不存在任务时的 `404`，并说明 `@Valid`、`BusinessException` 和 `GlobalExceptionHandler` 各自的作用。
