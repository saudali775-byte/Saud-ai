# SAUD AI Cloud Setup

SAUD AI uses one Cloudflare Worker for AI chat, text-to-image generation, and photo editing. Your OpenAI API key stays on the server and is never stored in the Android app.

## 1. Create an OpenAI API key
1. Open https://platform.openai.com/api-keys and create a dedicated API key.
2. Enable API billing / add credits. ChatGPT subscription and API billing are separate.
3. Never paste the key into the Android app, a chat, or GitHub source code.

## 2. Deploy the Cloudflare Worker
1. Open Cloudflare Dashboard -> Workers & Pages.
2. Create a Worker named `saud-ai-worker`.
3. Open the Worker editor and replace its code with the full contents of `cloud-worker/src/index.js` from this repository.
4. Deploy the Worker.
5. Open Worker Settings -> Variables and Secrets.
6. Add a secret named `OPENAI_API_KEY` and paste your API key into its value.
7. Save / deploy the updated Worker.
8. Copy the Worker URL, for example `https://saud-ai-worker.<your-subdomain>.workers.dev`.

Optional: set a Worker variable `CHAT_MODEL` to change the chat model. The default is `gpt-6.2-sol`.

## 3. Connect the Android app
1. Install the latest SAUD AI APK.
2. Open the Chat tab and paste the Worker URL into **Cloud backend URL**.
3. Send a message. The same URL is shared with Image Studio, so you only need to set it once.
4. Open Image Studio to generate an image or edit a selected photo.

## Supported routes
- `POST /chat`: JSON body with a `messages` array containing role/content pairs.
- `POST /generate`: JSON body `{"prompt":"Describe the image" }`.
- `POST /edit`: multipart form fields `prompt` and `image`.

## Cost and security
- API usage is billed separately from ChatGPT and consumes your OpenAI API credits.
- Image generation and editing are paid API operations; unlimited use is not promised.
- The Worker URL is public. Before sharing the app publicly, configure Cloudflare rate limiting / abuse protection and OpenAI usage alerts or spending limits.
- Do not put the OpenAI API key in the Android app or GitHub repository.
