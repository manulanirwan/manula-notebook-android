# Manula Notebook Android

An AI-powered research and learning notebook for Android, powered by Google's Gemini API.

Manula Notebook helps you collect sources, ask questions about your materials, generate study content, and organize research in one place.

> **Note:** Manula Notebook is an independent project and is not affiliated with or endorsed by Google.

## Features

* Create and manage notebooks
* Add and organize multiple sources
* PDF and document sources
* Image sources
* Audio sources
* Website URL sources
* YouTube URL sources
* Source-grounded AI chat
* Ask questions about selected or all notebook sources
* Source citations when supported by the retrieval system
* Source preview
* Notes and saved research
* AI-generated summaries
* Study guides
* FAQs
* Briefing documents
* Key points
* Glossary generation
* Quizzes
* Flashcards
* Audio Overview
* Audio playback
* Search across notebooks, sources, notes, and chats
* Light and dark themes
* Local notebook and conversation storage
* Offline access to saved notebook content

## AI

Manula Notebook uses Google's Gemini API for AI-powered tasks such as:

* Source-based question answering
* Summarization
* Study material generation
* Quiz generation
* Flashcard generation
* Research assistance
* Multimodal content analysis
* Audio overview generation where supported

The application is designed around source-grounded responses rather than generic chat.

## Architecture

```text
Android App
     |
     v
ViewModel
     |
     v
Repository
     |
     +----> Source Processing
     |
     +----> Retrieval
     |
     +----> Local Database
     |
     v
Gemini Service
     |
     v
Gemini API
```

## Target Platform

The primary target is older Android hardware, including:

* Android 8.1 Oreo
* API 27
* Vivo Y93

The project is designed to keep memory usage and unnecessary background work low.

## Tech Stack

* Kotlin
* Android
* Jetpack libraries
* Jetpack Compose where compatible with the target configuration
* Gemini API
* Local database/storage
* Android Text-to-Speech
* Android media and device APIs

## Security

Do not hard-code a production Gemini API key into the APK.

For production deployments, use a secure architecture:

```text
Android App
     |
     v
Secure Backend
     |
     v
Gemini API
```

Never commit secrets, API keys, or private credentials to this repository.

## Project Status

This project is under active development.

The current focus is building a practical source-grounded AI notebook experience for older Android devices.

## Roadmap

* Improve source retrieval
* Improve citation accuracy
* Improve PDF and document processing
* Improve YouTube and web source processing
* Expand study tools
* Improve Audio Overview
* Add export and backup features
* Improve performance on older devices
* Add secure backend infrastructure

## Disclaimer

Manula Notebook is an independent application created for research, learning, and personal productivity.

Google, Gemini, and related trademarks belong to their respective owners.

## License

Add your preferred license before publishing the project for external contributions.
