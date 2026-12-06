const OPENAI_URL = "https://api.openai.com/v1/images";

export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });
    const json = (body, status = 200) => new Response(JSON.stringify(body), {
      status, headers: { ...cors, "Content-Type": "application/json" }
    });
    if (!env.OPENAI_API_KEY) return json({ error: "Server API key is not configured." }, 500);
    if (request.method !== "POST") return json({ error: "Use POST." }, 405);

    const url = new URL(request.url);
    if (url.pathname !== "/generate" && url.pathname !== "/edit") return json({ error: "Not found." }, 404);

    try {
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
