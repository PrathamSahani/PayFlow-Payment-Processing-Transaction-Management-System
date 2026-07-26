# PayFlow - Payment Processing Microservice

A comprehensive Spring Boot microservice for handling payment processing with JWT security, idempotency checks, real-time transaction tracking, and webhook integration.

## Features

- **JWT-based Authentication**: Secure API endpoints with Spring Security and JWT token validation
- **Idempotency Protection**: Prevents duplicate payment requests using idempotency keys
- **Transactional Integrity**: @Transactional blocks ensure atomic wallet debits and transaction records
- **Simulated Payment Gateway**: Async payment processing with webhook callbacks
- **Real-time Status Tracking**: Transaction status updates from PENDING to SUCCESS/FAILED
- **User-friendly UI**: Modern Thymeleaf-based web interface
- **Centralized Exception Handling**: Consistent error responses with @ControllerAdvice
- **Structured Logging**: SLF4J/Logback for transaction tracing
- **API Documentation**: Swagger/OpenAPI for easy integration
- **Comprehensive Testing**: JUnit 5 + Mockito tests covering core flows

## Architecture

```
Client → JWT Filter → Controller → Service → Repository → MySQL
              ↓              ↓           ↓            ↓
         Validation   Idempotency   @Transactional  Entities
              ↓              ↓           ↓            ↓
         401/200     Duplicate?   Wallet+Txn     Users/Wallets/
              ↓              ↓           ↓            Transactions
                      Return Original   Both/None
```

## Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **MySQL 8.0+**
- **Git** (optional)

## Step-by-Step Setup Instructions

### 1. Install MySQL Database

#### Windows:
```bash
# Download MySQL Installer from https://dev.mysql.com/downloads/installer/
# Run the installer and follow the setup wizard
# Set root password (default in this project: root)
```

#### Linux/Mac:
```bash
# Ubuntu/Debian
sudo apt update
sudo apt install mysql-server
sudo mysql_secure_installation

# macOS (using Homebrew)
brew install mysql
brew services start mysql
```

### 2. Create Database

```bash
# Login to MySQL
mysql -u root -p

# Create database
CREATE DATABASE payflow;

# Exit MySQL
EXIT;
```

### 3. Clone or Download Project

```bash
# Navigate to your desired directory
cd "c:/Users/HP/Downloads/Spring Boot/"

# The project is already in PayFlow directory
cd PayFlow
```

### 4. Configure Database Connection

Edit `src/main/resources/application.properties` if your MySQL credentials differ:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/payflow?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=root  # Change to your MySQL password
```

### 5. Build the Project

```bash
# Using Maven
mvn clean install

# Or skip tests
mvn clean install -DskipTests
```

### 6. Run the Application

```bash
# Using Maven
mvn spring-boot:run

# Or run the JAR directly
java -jar target/payflow-1.0.0.jar
```

### 7. Access the Application

Once the application starts (default port: 8080):

- **Web UI**: http://localhost:8080
- **Login Page**: http://localhost:8080/login
- **Register Page**: http://localhost:8080/register
- **Dashboard**: http://localhost:8080/dashboard (after login)
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API Docs**: http://localhost:8080/api-docs

## First-Time Usage

### 1. Register a User

1. Navigate to http://localhost:8080/register
2. Fill in the registration form:
   - Username: `testuser`
   - Email: `test@example.com`
   - Full Name: `Test User`
   - Password: `password123`
3. Click "Create Account"
4. You'll be redirected to the login page

### 2. Login

1. Navigate to http://localhost:8080/login
2. Enter your credentials:
   - Username: `testuser`
   - Password: `password123`
3. Click "Sign In"

### 3. Explore Dashboard

After login, you'll see:
- Your wallet balance (initially ₹10,000)
- Wallet number
- Transaction statistics
- Recent transactions list

### 4. Make a Payment

1. Click "New Payment" in the navigation
2. Fill in payment details:
   - Amount: e.g., 500.00
   - Currency: INR
   - Merchant ID: e.g., MERCHANT001
   - Description: e.g., "Test payment"
3. Click "Process Payment"
4. Transaction will be created with PENDING status
5. After 2-5 seconds, the simulated gateway will update status to SUCCESS or FAILED

## API Endpoints

### Authentication

#### Register
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123",
  "email": "test@example.com",
  "fullName": "Test User"
}
```

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123"
}
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "userId": 1,
  "username": "testuser",
  "role": "USER"
}
```

### Payments

#### Initiate Payment
```http
POST /api/payments
Authorization: Bearer {token}
Idempotency-Key: unique-uuid-v4
Content-Type: application/json

{
  "amount": 500.00,
  "currency": "INR",
  "description": "Test payment",
  "merchantId": "MERCHANT001"
}
```

#### Get Transaction Status
```http
GET /api/payments/{transactionId}
Authorization: Bearer {token}
```

### Wallet

#### Get Wallet Info
```http
GET /api/wallet
Authorization: Bearer {token}
```

### Webhook

#### Payment Webhook (Internal)
```http
POST /api/webhook/payment
Content-Type: application/json

{
  "transactionId": "TXN1234567890",
  "status": "SUCCESS",
  "gatewayTransactionId": "GW12345678",
  "failureReason": null
}
```

## Testing

### Run All Tests
```bash
mvn test
```

### Run Specific Test Class
```bash
mvn test -Dtest=PaymentServiceTest
mvn test -Dtest=AuthServiceTest
mvn test -Dtest=WalletTest
```

### Test Coverage

The project includes tests for:
- Payment initiation with idempotency checks
- Duplicate payment prevention
- Insufficient balance handling
- Webhook processing (success and failure scenarios)
- User registration and login
- Wallet debit/credit operations
- Transaction rollback scenarios

## Project Structure

```
PayFlow/
├── src/
│   ├── main/
│   │   ├── java/com/payflow/
│   │   │   ├── config/           # Configuration classes
│   │   │   ├── controller/       # REST and Web controllers
│   │   │   ├── dto/              # Data Transfer Objects
│   │   │   ├── entity/           # JPA Entities
│   │   │   ├── exception/        # Exception handling
│   │   │   ├── gateway/          # Payment gateway simulation
│   │   │   ├── repository/       # JPA Repositories
│   │   │   ├── security/         # JWT and Security config
│   │   │   ├── service/          # Business logic
│   │   │   └── PayFlowApplication.java
│   │   └── resources/
│   │       ├── templates/        # Thymeleaf templates
│   │       ├── application.properties
│   │       └── logback-spring.xml
│   └── test/
│       └── java/com/payflow/
│           ├── entity/
│           └── service/
├── pom.xml
└── README.md
```

## Configuration

### JWT Configuration
```properties
jwt.secret=PayFlowSecretKeyForJWTTokenGenerationAndValidation2024
jwt.expiration=86400000  # 24 hours in milliseconds
```

### Database Configuration
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/payflow
spring.datasource.username=root
spring.datasource.password=root
spring.jpa.hibernate.ddl-auto=update
```

### Logging Configuration
```properties
logging.level.com.payflow=DEBUG
logging.level.org.springframework.security=DEBUG
```

## Troubleshooting

### Database Connection Issues

**Error**: `Communications link failure`

**Solution**:
1. Ensure MySQL is running: `sudo systemctl status mysql` (Linux) or check MySQL Service (Windows)
2. Verify credentials in `application.properties`
3. Check if database exists: `SHOW DATABASES;` in MySQL

### Port Already in Use

**Error**: `Port 8080 is already in use`

**Solution**:
```properties
# Change port in application.properties
server.port=8081
```

### Build Failures

**Error**: Maven build fails

**Solution**:
```bash
# Clean and rebuild
mvn clean install -U

# Skip tests if needed
mvn clean install -DskipTests
```

### JWT Token Issues

**Error**: `401 Unauthorized`

**Solution**:
1. Ensure token is included in Authorization header
2. Check token hasn't expired (default: 24 hours)
3. Verify JWT secret matches between requests

## Security Features

- **Password Encryption**: BCrypt hashing for all passwords
- **JWT Validation**: Signature and expiry checks on every request
- **Role-based Access**: USER and ADMIN roles
- **CSRF Protection**: Disabled for API endpoints, enabled for web
- **Input Validation**: Jakarta Validation on all DTOs

## Idempotency Explained

The system prevents duplicate payments using idempotency keys:

1. Client generates a unique UUID for each payment attempt
2. Includes it in the `Idempotency-Key` header
3. Server checks if key exists before processing
4. If exists, returns original transaction result
5. If new, processes payment and stores the key

**Example Scenario**:
- Customer taps "Pay" for ₹5,000
- Network times out before response
- App retries with same idempotency key
- System returns original success result
- Only ₹5,000 is debited (not ₹10,000)

## Transaction Flow

1. **Initiation**: Client sends payment request with JWT and idempotency key
2. **Validation**: Spring Security validates JWT token
3. **Idempotency Check**: Service checks for duplicate keys
4. **Transaction Block**: @Transactional debits wallet and creates transaction record
5. **Gateway Call**: Simulated gateway processes payment asynchronously
6. **Webhook**: Gateway sends callback with final status
7. **Status Update**: Transaction updated to SUCCESS or FAILED
8. **Refund**: If failed, wallet is credited back

## Monitoring and Logs

Logs are stored in `./logs/payflow.log` with:
- Transaction initiation and completion
- Authentication attempts
- Payment gateway callbacks
- Error details with stack traces

View logs:
```bash
# Windows
type logs\payflow.log

# Linux/Mac
tail -f logs/payflow.log
```

## API Documentation

Access Swagger UI at http://localhost:8080/swagger-ui.html for:
- Interactive API testing
- Request/response examples
- Authentication setup
- Endpoint descriptions

## Production Considerations

For production deployment:

1. **Change JWT Secret**: Use a strong, randomly generated secret
2. **Database Security**: Use environment variables for credentials
3. **HTTPS**: Enable SSL/TLS for all endpoints
4. **Rate Limiting**: Add rate limiting for payment endpoints
5. **Monitoring**: Integrate with monitoring tools (Prometheus, Grafana)
6. **Backup**: Regular database backups
7. **Load Balancing**: Deploy multiple instances behind a load balancer
8. **Circuit Breaker**: Add resilience patterns for gateway calls

## Support

For issues or questions:
1. Check the troubleshooting section
2. Review application logs
3. Verify database connectivity
4. Check JWT token validity

## License

This project is for educational and demonstration purposes.

## Version

Current Version: 1.0.0
Spring Boot Version: 3.2.0
Java Version: 17
