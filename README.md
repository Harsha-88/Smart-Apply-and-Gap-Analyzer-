# Smart Apply & Gap Analyzer

Smart Apply & Gap Analyzer is a full-stack web application that helps students understand how well their resume matches a job description.

The application automatically extracts information from a resume, compares it with a job description, identifies missing skills, recommends learning resources, and generates a personalized cover letter.

## Features

- Resume parsing (PDF and DOCX)
- Skill extraction
- Job description matching
- Match percentage calculation
- Missing skill analysis
- Learning resource suggestions
- AI-generated cover letter
- Export cover letter

## Tech Stack

### Frontend
- HTML
- CSS
- JavaScript

### Backend
- Java
- Spring Boot
- Spring Data JPA
- MySQL
- Maven

### AI
- Groq API (Llama 3.1)

## Project Structure

```
Smart_Apply_Skill_Analyzer/
│
├── frontend/
├── backend/
└── README.md
```

## Setup

1. Clone the repository.

```
git clone https://github.com/Harsha-88/Smart-Apply-and-Gap-Analyzer-.git
```

2. Configure MySQL.

3. Create `application.properties` inside:

```
backend/src/main/resources/
```

Add your database details and Groq API key.

4. Run the backend.

```
cd backend
mvn spring-boot:run
```

5. Open `frontend/index.html` in your browser.

## Future Improvements

- Better resume parsing
- More accurate job matching
- OCR support for scanned resumes
- Better ATS scoring
- More AI-powered suggestions

## Author

Harsha Shree Parashar
