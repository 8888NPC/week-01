# 第 3 周 · MySQL、MyBatis-Plus 与事务

沿用原工程名和包名。Java 21、Maven、Spring Boot 3、MySQL 8.4。MyBatis-Plus 负责 CRUD 和数据库分页。

## 启动

已配置本机独立实例时，在项目根目录打开 PowerShell，分别用下面两条命令启动任务台或运行验收。脚本读取当前 Windows 账户加密保存的本机配置，按需启动 33306 端口的 MySQL。脚本执行策略仅适用于该次进程。

```powershell
powershell -ExecutionPolicy RemoteSigned -File .\week03.ps1
powershell -ExecutionPolicy RemoteSigned -File .\week03.ps1 -Verify
```

其他电脑先创建两个空库，给应用账号授予对应库的建表、索引、外键及读写权限。

```sql
CREATE DATABASE IF NOT EXISTS week03 CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS week03_test CHARACTER SET utf8mb4;
```

按实际环境设置账号和端口。示例假设同一个本地账号可以使用两个库。

```powershell
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '3306'
$env:DB_USER = 'week03'
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message 'MySQL').GetNetworkCredential().Password
$env:TEST_DB_URL = "jdbc:mysql://$($env:DB_HOST):$($env:DB_PORT)/week03_test"
$env:TEST_DB_USER = $env:DB_USER
$env:TEST_DB_PASSWORD = $env:DB_PASSWORD
mvn clean verify
mvn spring-boot:run
```

启动时自动执行 [init.sql](src/main/resources/db/init.sql)，只建缺少的表，保留已有记录。新库没有预置数据。接口无需登录，仅供本地实训。

## 演示步骤

1. 打开[任务台](http://127.0.0.1:8080/)，点击「新建项目」，同时填入首个任务，保存后核对项目和任务归属。
2. 再新建两条任务，切换为每页 2 条，翻页后搜索标题并切换状态。顶部统计覆盖全部任务。
3. 编辑任务可以更换项目或移为独立任务。直接删除有任务的项目会返回 409。
4. 重启应用后核对任务 ID 和标题。[Swagger UI](http://127.0.0.1:8080/swagger-ui.html) 可逐个调用接口。

## ER 图

```mermaid
erDiagram
    projects |o--o{ tasks : contains
    projects {
        BIGINT id PK
        VARCHAR name
        VARCHAR description
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    tasks {
        BIGINT id PK
        BIGINT project_id FK
        VARCHAR title
        VARCHAR description
        VARCHAR status
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
```

一个项目可以包含多个任务。每个任务最多属于一个项目，空外键表示独立任务。组合索引分别覆盖项目与状态、状态与 ID 的查询。标题按字面子串匹配。

## REST API

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET、POST | /api/projects | 项目列表、新建 |
| GET、PUT、DELETE | /api/projects/{id} | 详情、替换、删除 |
| POST | /api/projects/with-task | 创建项目并添加首个任务 |
| GET、POST | /api/tasks | 全量列表、新建 |
| GET、PUT、DELETE | /api/tasks/{id} | 详情、替换、删除 |
| GET | /api/tasks/page | 组合搜索，ID 倒序 |
| GET | /api/tasks/counts | 各状态总数 |

[分页示例](http://127.0.0.1:8080/api/tasks/page?page=1&size=2) 支持 page（默认 1）、size（默认 10，范围 1–100）、keyword、projectId、status（TODO、IN_PROGRESS、DONE）。响应 data 包含 page、size、total、pages、records。任务 PUT 为完整替换，省略 projectId 会解除关联。

创建项目和首个任务时，任务自动关联新项目。请求体如下。

```json
{
  "project": {"name": "第三周验收", "description": "数据库实训"},
  "firstTask": {"title": "验证事务", "status": "TODO"}
}
```

## 测试与团队验收

[Week03Test](src/test/java/com/example/week01/Week03Test.java) 中的 rollsBackProjectWhenTaskInsertFails 直接调用事务服务，在项目写入后用空状态触发任务表非空约束。该用例关闭测试本身的事务，异常后分别核对两张表的行数，验证业务事务回滚。HTTP 参数校验失败不会进入此事务。

未设置 TEST_DB_URL 时，Maven 使用 H2 的 MySQL 兼容模式快速回归。GitHub Actions 使用 MySQL 8.4。重建验收请用全新的空测试库，或仅在确认可清空的专用 week03_test 库中先删除 tasks 再删除 projects，然后重新运行 MySQL 测试。不要把测试连接指向演示库。

从 feature/week-03-mysql 向 main 发起 PR，附上测试结果，请组员检查外键、分页和回滚逻辑。组员批准并合并后，在更新后的 main 上创建并推送 week-03 标签。
