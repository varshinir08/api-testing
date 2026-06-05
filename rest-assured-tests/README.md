# OneAppetite — REST Assured Automation Suite

Stand-alone Maven project that exercises every endpoint listed in the API
spec (Auth, Users, Location, Vendors, Menu, Cart, Orders, Wallet,
Notifications, Admin).

The suite is **self-seeding**: it creates its own employee, vendor, admin,
menu item, cart, and order against the live service, then chains the
generated IDs through a static `TestContext` so later tests reuse them.
You do **not** need any pre-existing accounts in the database — only at
least one `(city, campus, building)` row that the suite can discover.

## Prerequisites
- JDK 17+
- Maven 3.9+
- Running OneAppetite backend (default `https://oneappetite.onrender.com`)
- The backend's allowed email domains include `cognizant.com` (used by the
  suite). If your deployment changes the whitelist, update `TestData.CORPORATE_DOMAIN`.
- Render's free dyno sleeps after ~15 min — the suite auto-warms the
  service before any assertion runs (up to 12 retries x 5s).

## Run
```bash
# from this folder
mvn clean test
```

Override host or timeouts without editing files:
```bash
mvn -DbaseUri=https://your-render-url -Dwarmup.maxAttempts=20 clean test
```

## Test order (load-bearing)
TestNG runs `testng.xml` top-to-bottom with `preserve-order="true"`, and
each class uses `@Test(priority=N)` for intra-class order:

| # | Module        | What it creates / asserts                                        |
|---|---------------|------------------------------------------------------------------|
| 1 | location      | Discovers cityId → campusId → buildingId                         |
| 2 | auth          | Registers a fresh employee, vendor, admin; verifies login        |
| 3 | users         | Profile / password / notifications on the new employee + vendor  |
| 4 | vendors       | Lists vendors in the building — confirms our vendor appears      |
| 5 | menu          | Creates a menu item under the new vendor; CRUD; stock toggle     |
| 6 | wallet        | Reads seeded balance; tops it up                                 |
| 7 | cart          | Adds → reduces → views → places → history                        |
| 8 | orders        | Vendor sees the placed order; status advances PLACED→PREPARING→READY |
| 9 | notifications | Top-up + status changes have produced entries; mark-all-read     |
|10 | admin         | List all users; toggle the new vendor; self-toggle rejected      |

## Layout
```
rest-assured-tests/
├── pom.xml
├── testng.xml
└── src/test
    ├── java/com/oneappetite/tests
    │   ├── base/BaseTest.java
    │   ├── utils/{ConfigManager,TestContext,TestData}.java
    │   ├── auth/AuthTests.java
    │   ├── users/UsersTests.java
    │   ├── location/LocationTests.java
    │   ├── vendors/VendorsTests.java
    │   ├── menu/MenuTests.java
    │   ├── wallet/WalletTests.java
    │   ├── cart/CartTests.java
    │   ├── orders/OrdersTests.java
    │   ├── notifications/NotificationsTests.java
    │   └── admin/AdminTests.java
    └── resources/config.properties
```
