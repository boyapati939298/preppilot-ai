# PrepPilot AI 🚀

### AI-Powered Learning & Technical Interview Preparation Platform

PrepPilot AI is an intelligent learning and interview preparation platform designed to help students and job seekers prepare for technical interviews through personalized learning paths, AI-generated questions, coding assessments, and AI-powered mock interviews.

## 🎯 Key Features

- User Authentication and Role-Based Access (`STUDENT`, `ADMIN` — implemented)
- Learning Management System *(planned)*
- AI Interview Question Generator *(planned)*
- AI Mock Interview Simulator *(planned)*
- Coding Practice Platform *(planned)*
- AI Answer Evaluation *(planned)*
- Personalized Learning Recommendations *(planned)*
- Quiz and Assessment Management *(planned)*
- AI Resume Analyzer *(planned)*
- Student Progress Analytics *(planned)*
- Admin Dashboard *(initial overview implemented)*

## 🛠️ Technology Stack

- **Frontend:** React.js (Vite), JavaScript, HTML5, CSS3
- **Backend:** Java 25, Spring Boot 4, Spring Security (stateless JWT), REST APIs
- **Database:** MongoDB (Spring Data MongoDB)
- **Generative AI:** Spring AI 2, OpenAI API
- **Tools:** Git, GitHub, Postman, IntelliJ IDEA, VS Code

## 📁 Repository Layout

```text
preppilot-ai/
├── backend/       # Spring Boot application
├── frontend/      # React application (Vite)
├── docs/          # Architecture & API documentation
├── README.md
├── .gitignore
└── LICENSE
```

See [docs/architecture.md](docs/architecture.md) and [docs/api.md](docs/api.md) for details.

## 🚀 Getting Started

### Prerequisites
- Java 25 JDK
- Node.js 20+ and npm
- MongoDB (local instance or MongoDB Atlas URI)
- OpenAI API key (optional for booting; required when invoking AI features)

### Backend Setup

```bash
cd backend
cp .env.example .env   # or set env vars in your shell/IDE
./mvnw spring-boot:run # Windows PowerShell: .\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. Health check: `GET /api/health`.

### Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

The app runs on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

## 🎓 Project Objective

To provide an intelligent and personalized platform that helps students identify skill gaps, improve technical knowledge, practice coding, and prepare confidently for technical interviews.

## 🚧 Project Status

Under Development — initial project scaffold, stateless JWT authentication (`STUDENT`/`ADMIN`), Spring AI OpenAI gateway, and core React pages are in place.
