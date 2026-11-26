# AI provider adapter

`AiProvider` defines two operations: generate interview questions from resume text and evaluate a transcript against a question. `AiProviderRouter` selects the provider from `AI_PROVIDER`.

## Demo mode

`AI_PROVIDER=demo` is the default. It enables local end-to-end testing without a key, external model call, or billing. Its questions and evaluation logic are deliberately simple. It is not equivalent to a language model and its numeric score must be treated as a development placeholder.

## Gemini mode

Set `AI_PROVIDER=gemini` and `GEMINI_API_KEY`. The model name is configurable through `GEMINI_MODEL`; the default is `gemini-3.8-flash` at the time this project was generated. The provider uses Gemini's `generateContent` REST endpoint and requests JSON responses to keep the response contract predictable.

Do not embed API keys in React code. Only the Java server calls Gemini. Future providers can implement `AiProvider` and be selected in `AiProviderRouter` without changing REST controllers or database entities.

The AI score evaluates answer content: relevance, clarity, completeness and evidence. It is not a hiring score and must not be described as a measurement of confidence, personality, honesty or employability.
