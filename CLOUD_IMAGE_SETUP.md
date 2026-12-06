# SAUD AI Cloud Image Setup

This adds text-to-image generation and photo editing to the Android app using OpenAI's GPT Image API through a Cloudflare Worker.

## 1. Create the cloud API key
1. Open https://platform.openai.com/api-keys and create a dedicated API key.
2. Add billing/credits to the API account. ChatGPT subscription and API billing are separate.
3. Do not paste the key into the Android app or commit it to GitHub.

## 2. Deploy the backend
1. Create a Cloudflare account and open Workers & Pages.
2. Create a Worker named `saud-ai-image-worker`.
3. Paste the contents of `cloud-worker/src/index.js` into its editor and deploy.
4. In Worker Settings -> Variables and Secrets, add secret `OPENAI_API_KEY` with your OpenAI API key.
5. Redeploy if Cloudflare asks.
6. Copy the Worker URL, for example `https://saud-ai-image-worker.<your-subdomain>.workers.dev`.

For production, enable Cloudflare rate limiting / abuse protection on this Worker and set a spending limit or usage alerts in the API account. The Worker URL is public; never expose the API key.

## 3. Connect the Android app
1. Install the new SAUD AI APK.
2. Open Image Studio.
3. Paste the Worker URL in Cloud backend URL.
4. Enter a prompt and tap Generate, or choose a photo and tap Edit photo.

## API routes
- `POST /generate`: JSON body `{"prompt":"..."}`
- `POST /edit`: multipart form fields `prompt` and `image`

The backend uses `gpt-image-2.6-flare` for generation and `gpt-image-2.6-sunburst` for edits. The API returns base64 PNG data. Image requests consume paid API credits and are subject to provider policies and rate limits; unlimited generation is not promised.
