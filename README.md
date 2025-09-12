# 🚀 DocGen CLI - AI-Powered Spring Boot Documentation Generator


DocGen CLI is an intelligent **command-line tool** that automatically generates documentation for Spring Boot applications using **AI enhancement** and **static code analysis**.

---

## ✨ Features
- 🔍 **Code Analysis**: Deep Spring Boot project parsing via JavaParser  
- 🤖 **AI-Powered Docs**: LangChain4j + OpenAI for human-readable explanations  
- 📊 **Multiple Formats**: Markdown, HTML, PDF, OpenAPI specs  
- 🏗 **Diagrams**: Auto-generated PlantUML class & component diagrams  
- ⚡ **Fast & Configurable**: Multi-threaded execution with customizable templates  

---

## 📋 Requirements
- ☕ Java **21+**  
- 🛠 Maven **3.6+**  
- 🔑 OpenAI API Key *(for AI enhancement)*  

---

## 🛠 Installation

### 1️⃣ Download Pre-built JAR
```bash
wget https://github.com/your-org/docgen-cli/releases/latest/download/docgen-1.0.0-jar-with-dependencies.jar
java -jar docgen-1.0.0-jar-with-dependencies.jar generate-docs --path ./my-spring-app

git clone https://github.com/your-org/docgen-cli.git
cd docgen-cli
mvn clean package -Pcli
java -jar target/docgen-1.0.0-jar-with-dependencies.jar generate-docs --path ./my-spring-app


mvn clean package -Pnative
./target/docgen generate-docs --path ./my-spring-app


# Generate docs for current directory
java -jar docgen.jar generate-docs

# Generate docs for a specific project
java -jar docgen.jar generate-docs --path ./my-spring-boot-app


export OPENAI_API_KEY="your-api-key"
java -jar docgen.jar generate-docs --path ./my-app --ai-enhance


docs/
├── README.md
├── controllers.md
├── services.md
├── repositories.md
├── entities.md
├── openapi.yaml
├── diagrams/
│   ├── class-diagram.puml
│   └── component-diagram.puml
├── html/documentation.html
└── pdf/documentation.pdf


ai.enhance=true
ai.provider=openai
ai.model=gpt-4
output.formats=markdown,html,openapi



