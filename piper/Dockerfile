# Free, offline neural text-to-speech (Piper) for the reader's Listen buttons.
# Only Spring Boot talks to it (POST /synthesize, GET /voices); it is not published to the internet.
FROM python:3.11-slim

RUN pip install --no-cache-dir "piper-tts[http]==1.8.0"

# Female voices: Hindi (priyamvada), Nepali (Google, speaker 0), English (amy). About 200 MB in all.
# There is no Gujarati Piper voice; Gujarati is read by the visitor's own device.
# Licences: hi_IN-priyamvada is CC BY-NC-SA 4.0 (non-commercial use only); ne_NP-google is CC BY-SA 4.0.
ARG VOICES="en_US-amy-medium hi_IN-priyamvada-medium ne_NP-google-medium"
WORKDIR /voices
RUN python -m piper.download_voices --data-dir /voices ${VOICES}

RUN useradd --system --no-create-home piper
USER piper
EXPOSE 5000
CMD ["python", "-m", "piper.http_server", "--host", "0.0.0.0", "--port", "5000", "--data-dir", "/voices", "-m", "en_US-amy-medium"]
