const OPENAI_URL = "https://api.openai.com/v1/images";
const RESPONSES_URL = "https://api.openai.com/v1/responses";

export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/") {
      return new Response(JSON.stringify({ service: "SAUD GPT API", status: "online", routes: ["/chat", "/generate", "/edit"] }), {
        headers: { ...cors, "Content-Type": "application/json" }
      });
    }
    const json = (body, status = 200) => new Response(JSON.stringify(body), {
      status, headers: { ...cors, "Content-Type": "application/json" }
    });
    if (!env.OPENAI_API_KEY) return json({ error: "Server API key is not configured." }, 500);
    if (request.method !== "POST") return json({ error: "Use POST." }, 405);

    if (!["/chat", "/generate", "/edit"].includes(url.pathname)) return json({ error: "Not found." }, 404);

    try {
      if (url.pathname === "/chat") {
        const body = await request.json();
        if (!Array.isArray(body.messages) || body.messages.length === 0 || body.messages.length > 20) {
          return json({ error: "Send between 1 and 20 chat messages." }, 400);
        }
        const messages = body.messages.map(item => {
          if (!item || !["user", "assistant"].includes(item.role) || typeof item.content !== "string" || !item.content.trim() || item.content.length > 12000) {
            throw new Error("Each message needs a valid role and text (max 12000 characters).");
          }
          return { role: item.role, content: item.content.trim() };
        });
        if (messages[messages.length - 1].role !== "user") return json({ error: "The latest message must be from the user." }, 400);

        const upstream = await fetch(RESPONSES_URL, {
          method: "POST",
          headers: { "Authorization": `Bearer ${env.OPENAI_API_KEY}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            model: env.CHAT_MODEL || "gpt-5.6-sol",
            instructions: "You are SAUD GPT, a helpful personal assistant. Be accurate, warm, practical, and concise. The user often writes in Hindi or Hinglish; reply in the language and style they use. Never claim to have performed actions you cannot perform. If uncertain, say so.",
            input: messages,
            max_output_tokens: 1800
          })
        });
        const payload = await upstream.json();
        if (!upstream.ok) return json({ error: payload?.error?.message || "AI chat request failed." }, upstream.status);
        let reply = payload?.output_text || "";
        if (!reply && Array.isArray(payload?.output)) {
          for (const item of payload.output) {
            if (item.type === "message" && Array.isArray(item.content)) {
              reply += item.content.filter(part => part.type === "output_text").map(part => part.text || "").join("");
            }
          }
        }
        if (!reply.trim()) return json({ error: "AI provider returned no text." }, 502);
        return json({ reply: reply.trim() });
      }

      let upstream;
      if (url.pathname === "/generate") {
        const body = await request.json();
        if (!body.prompt || typeof body.prompt !== "string" || body.prompt.length > 32000) {
          return json({ error: "Prompt is required (max 32000 characters)." }, 400);
        }
        upstream = await fetch(OPENAI_URL + "/generations", {
          method: "POST",
          headers: { "Authorization": `Bearer ${env.OPENAI_API_KEY}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            model: "gpt-image-2.6-flare",
            prompt: body.prompt,
            size: "1024x1024",
            quality: "medium",
            output_format: "png",
            n: 1
          })
        });
      } else {
        const incoming = await request.formData();
        const prompt = incoming.get("prompt");
        const image = incoming.get("image");
        if (typeof prompt !== "string" || !prompt || !(image instanceof File)) {
          return json({ error: "A prompt and one image file are required." }, 400);
        }
        if (image.size > 20 * 1024 * 1024) return json({ error: "Image must be 20 MB or smaller." }, 413);
        const form = new FormData();
        form.set("model", "gpt-image-2.6-sunburst");
        form.set("prompt", prompt);
        form.set("quality", "medium");
        form.set("size", "1024x1024");
        form.set("image[]", image, image.name || "upload.jpg");
        upstream = await fetch(OPENAI_URL + "/edits", {
          method: "POST",
          headers: { "Authorization": `Bearer ${env.OPENAI_API_KEY}` },
          body: form
        });
      }

      const payload = await upstream.json();
      if (!upstream.ok) {
        const message = payload?.error?.message || "Image provider request failed.";
        return json({ error: message }, upstream.status);
      }
      const image = payload?.data?.[0]?.b64_json;
      if (!image) return json({ error: "Image provider returned no image." }, 502);
      return json({ image });
    } catch (error) {
      return json({ error: error?.message || "Unexpected server error." }, 500);
    }
  }
};
