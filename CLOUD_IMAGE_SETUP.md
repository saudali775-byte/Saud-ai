# SAUD GPT Cloud Setup

SAUD GPT uses one Cloudflare Worker for AI chat, text-to-image generation, and photo editing. The OpenAI API key stays on the server and is never stored in the Android app.

## 1. OpenAI API key
1. Open https://platform.openai.com/api-keys and create a dedicated API key.
2. Enable API billing / add credits. ChatGPT subscription and API billing are separate.
3. Never paste the key into the Android app, a chat, or GitHub source code.

## 2. Update the existing Cloudflare Worker
The existing Worker created for this app is named `saud-gpt-api`.
1. Open Cloudflare Dashboard -> Workers & Pages -> `saud-gpt-api`.
2. Choose Edit code.
3. Replace the starter Hello World contents with the complete source from `cloud-worker/src/index.js` in this repository.
4. Deploy.
5. Open Worker Settings -> Variables and Secrets.
6. Add a secret named `OPENAI_API_KEY` and paste your API key into its value.
7. Save / deploy the updated Worker.
8. Confirm that opening the Worker root URL returns JSON with service `SAUD GPT API` and status `online`.

The default chat model is `gpt-5.6-sol`. You can optionally set a Worker variable named `CHAT_MODEL` to another model ID enabled for your API project.

## 3. Connect the Android app
1. Install the latest SAUD GPT APK.
2. Open the Chat tab and paste the Worker URL into **Cloud backend URL**.
3. Send a message. The same URL is shared with Image Studio, so set it once.
4. Open Image Studio to generate an image or edit a selected photo.

## Supported routes
- `GET /`: health check.
- `POST /chat`: JSON body with a `messages` array containing role/content pairs.
- `POST /generate`: JSON body with a `prompt` string.
- `POST /edit`: multipart form fields `prompt` and `image`.

## Cost and security
- API usage is billed separately from ChatGPT and consumes OpenAI API credits.
- Image generation and editing are paid API operations; unlimited use is not promised.
- The Worker URL is public. Before sharing the app publicly, configure Cloudflare rate limiting / abuse protection and OpenAI usage alerts or spending limits.
- Do not put the OpenAI API key in the Android app or GitHub repository.
