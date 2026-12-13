# 转角集市 · 校园二手交易平台

本地演示项目，面向校内当面交易。卖家发布闲置，买家预约，双方确认交接。平台只记录商品和订单状态，不处理资金，也不验证真实学生身份。

## 启动

安装 Java 21 或更高版本。在包含 `campus-market.jar` 的目录双击 `start.cmd`，等待控制台出现 Started MarketApplication 后访问 [本地集市](http://127.0.0.1:18086/)。已启动时直接访问即可。使用 Ctrl+C 结束进程。

默认仅监听 127.0.0.1，数据保存在当前目录的 `data/campus.mv.db`。在同一目录重启时，原账号和交易记录会保留。若端口冲突，可在 PowerShell 中先执行 `$env:PORT='18087'`，再运行 `.\start.cmd` 并改用对应端口。

## 三分钟体验一次面交

1. 用普通窗口与隐私窗口分别打开网站。登录页可直接选择两个演示账号，或自行注册。
2. 选择卖家小林，点击「发布闲置」，填好分类、价格、成色和面交地点。实拍图选填，浏览器会压缩图片。未上传时显示分类示意图。
3. 切换到买家阿柚，按关键词或分类找到商品。点击心形图标收藏，打开详情，预约面交。
4. 在卖家窗口点「我的订单 → 我卖出的 → 确认面交」。回到买家窗口再次点击「我的订单」，当面验货后确认收货。
5. 若要测试取消，在交易完成前由买家或卖家取消，商品会再次进入集市。不同窗口之间请重新点选栏目刷新。

| 角色 | 账号 | 本地演示密码 |
| --- | --- | --- |
| 卖家 · 小林同学 | seller | campus88 |
| 买家 · 阿柚 | buyer | campus88 |

两个账号都可以发布和购买，不能自购。演示账号为公开测试账号，请勿存放真实个人资料。默认提供 8 件示例商品。关闭示例初始化需在首次连接空库前设置环境变量 `DEMO=false`，已有演示账号不会被删除。

## 开发与验证

使用 Java 21、Spring Boot 3.5.7、Spring MVC、MyBatis、Maven 及 Axios。静态资源在本地加载。依赖下载完成后无需前端开发服务器。

```powershell
mvn test
mvn package
java -jar target/campus-market.jar
```

- `src/main/java/cn/campus/market` 包含控制器、业务服务、Mapper、参数校验、演示数据及异常响应。
- `src/main/resources/schema.sql` 定义成员、商品、收藏、订单及索引。
- `src/main/resources/static` 是响应式页面、交互逻辑、SVG 插图和 Axios 发行文件及许可。
- `src/test/java/cn/campus/market/MarketTest.java` 覆盖身份验证、搜索收藏、上下架、订单权限、并发预约与取消后再购买。

## 切换 MySQL 8

默认使用 H2 文件库。切换 MySQL 前先停止原进程，在自己的 MySQL 实例创建独立空库 `campus_market`（utf8mb4），向专用账号授予该库的建表、建索引和读写权限。仅使用专用库，程序启动时自动初始化表结构。两种数据库独立存储，切换不会迁移数据。

```powershell
$env:DB_URL='jdbc:mysql://127.0.0.1:3306/campus_market?characterEncoding=UTF-8'
$env:DB_USER='campus'
$env:DB_PASSWORD=Read-Host -MaskInput 'MySQL password'
.\start.cmd
```

以上示例使用 PowerShell 7。默认测试使用 H2 内存库。设定 `TEST_URL`、`TEST_USER` 和 `TEST_PASS` 后运行 `mvn test` 可复用同一套用例验证 MySQL。请使用独立测试库，测试会写入模拟数据。

## 订单与接口

下单先在一个事务中将符合在售且非本人发布条件的单件商品标为已预订，再插入记录并保存成交价格。若更新行数不为 1，接口返回 409。确认、取消、完成按订单旧状态做条件更新，避免重复操作。

| 操作 | 订单变化 | 商品变化 |
| --- | --- | --- |
| 买家预约 | 新建 PENDING | LISTED → HELD |
| 卖家确认 | PENDING → CONFIRMED | 保持 HELD |
| 买家收货 | CONFIRMED → COMPLETED | HELD → SOLD |
| 双方任一方取消 | PENDING 或 CONFIRMED → CANCELLED | HELD → LISTED |

接口使用同源会话与 JSON，返回 data 和 message。密码用 BCrypt 散列。商品列表最多返回 200 条，图片单独按需读取。

| 方法与路径 | 功能 |
| --- | --- |
| POST /api/register、/api/login、/api/logout | 注册、登录、退出 |
| GET /api/session | 当前用户和演示模式 |
| GET /api/items | q、category、sort 和 scope 筛选 |
| POST /api/items | 发布商品 |
| GET /api/items/{id}/photo | 读取商品实拍图 |
| POST /api/items/{id}/{action} | star、unstar、list、hide 或 buy |
| GET /api/trades | 当前用户参与的订单 |
| POST /api/trades/{id}/{action} | confirm、cancel 或 complete |

## 使用范围

本项目用于本地学习和作品展示。未实现校方身份认证、在线支付、即时聊天、纠纷处理、运营审核与生产环境防护。请勿直接部署到公网。
