# Community Issue Reporting and Tracking System

A web-based application that allows residents to manage their accounts and supports the community issue reporting process.

## Technology Stack

### Frontend
- ReactJS
- Vite
- React Router
- Axios

### Backend
- Java
- Spring Boot
- Spring Security
- JWT Authentication
- BCrypt Password Hashing
- Maven
- JavaMailSender (Gmail SMTP)

### Database
- Supabase PostgreSQL

## Implemented Features

### Increment 1 – Authentication
- User registration
- User login and logout
- Password hashing using BCrypt
- JWT authentication
- Role-based access control
- Protected dashboard
- Input validation
- Duplicate email prevention

### Increment 2 – Profile and Password Management
- View authenticated user's profile
- Edit own profile
- Change password with current password verification
- New password confirmation
- Forgot Password through email
- Secure random password reset tokens
- SHA-256 hashing of reset tokens before database storage
- 15-minute reset token expiration
- Single-use reset tokens
- Password reset using BCrypt

## Project Structure

```text
Community-Issue-Reporting/
├── backend/
│   ├── src/main/java/edu/cit/gabutan/
│   │   ├── config/
│   │   ├── user/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   └── GlobalExceptionHandler.java
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── App.jsx
│   │   └── App.css
│   └── package.json
│
├── .gitignore
└── README.md
```

## Environment Configuration

The backend requires the following environment variables:

| Variable | Purpose |
|---|---|
| SUPABASE_DB_URL | PostgreSQL JDBC connection URL |
| SUPABASE_DB_USERNAME | Database username |
| SUPABASE_DB_PASSWORD | Database password |
| JWT_SECRET | Secret used for JWT signing |
| MAIL_USERNAME | Gmail sender address |
| MAIL_PASSWORD | Gmail App Password |

Configure these variables in your local environment before starting the backend.

Never commit actual credentials, passwords, or tokens to GitHub.

## Running the Backend

Open a terminal and navigate to the backend directory:

```bash
cd backend
```

Start the application:

```bash
./mvnw spring-boot:run
```

The backend runs on:

```text
http://localhost:8080
```

## Running the Frontend

Open another terminal:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

The frontend runs on:

```text
http://localhost:5173
```

## API Endpoints

### Authentication

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| GET | /api/auth/me | Authenticated |
| PUT | /api/auth/me | Authenticated |

### Password Management

| Method | Endpoint | Access |
|---|---|---|
| PUT | /api/auth/change-password | Authenticated |
| POST | /api/auth/forgot-password | Public |
| POST | /api/auth/reset-password | Public |

## Password Reset Process

1. User opens the Forgot Password page.
2. User enters a registered email address.
3. The backend generates a secure reset token.
4. The token hash is saved in the database.
5. A reset link is sent through email.
6. The user opens the link and enters a new password.
7. The backend validates the token and its expiration.
8. The new password is hashed using BCrypt.
9. The reset token is marked as used.

Reset tokens expire after 15 minutes and cannot be reused.

## Testing

The following features have been manually tested:

- Registration and login
- Profile viewing and editing
- Current password verification
- Successful password change
- Rejection of old passwords
- Gmail password reset email delivery
- Successful password recovery
- Rejection of expired reset tokens
- Rejection of reused reset tokens
- Rejection of invalid reset tokens
- Password confirmation validation
- Unauthorized profile access and modification
- Unauthorized password changes

Build verification:

Backend:

```bash
./mvnw clean verify
```

Frontend:

```bash
npm run build
```

## Development Notes

- The application uses environment variables for database, JWT, and email credentials.
- The local development frontend uses port 5173.
- The database uses Supabase PostgreSQL.
- Gmail SMTP is currently used for password reset email delivery. The approved SRS specifies SendGrid, so this substitution should be confirmed with the instructor.
- Deployment configuration and additional system features remain part of the continuing project development.

## Running Backend Tests

The backend uses Maven and JUnit for automated testing.

1. Open a terminal in the backend directory.
2. Configure the required environment variables in your `.env` file.
3. Load the environment variables and run the tests:

```bash
set -a
source .env
set +a

./mvnw test
```

The test results will be displayed in the terminal. Maven test reports are generated in `backend/target/surefire-reports/`.

The automated tests cover application startup, report validation, authentication, authorization, missing resources, and external integration failure handling.