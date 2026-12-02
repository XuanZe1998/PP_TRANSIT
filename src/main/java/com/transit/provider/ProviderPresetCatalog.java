package com.transit.provider;

import java.util.List;

/**
 * Curated catalog of official OpenAI-compatible, Anthropic, Gemini, and self-hosted
 * upstream provider presets. Every preset lists its official API base URL and protocol
 * without claiming live verification until an administrator supplies a valid credential
 * and runs model discovery / health probing.
 */
public final class ProviderPresetCatalog {

    private ProviderPresetCatalog() {
    }

    public record Preset(
            String id,
            String name,
            String region,
            String protocol,
            String baseUrl,
            String authHeader,
            boolean supportsModelDiscovery,
            String docsUrl,
            String note
    ) {
    }

    private static final List<Preset> PRESETS = List.of(
            // International official providers
            new Preset("openai", "OpenAI", "international", "openai-compatible",
                    "https://api.openai.com/v1", "Authorization: Bearer", true,
                    "https://platform.openai.com/docs/api-reference", "GPT / o 系列、Embeddings、Images、Audio"),
            new Preset("anthropic", "Anthropic Claude", "international", "anthropic",
                    "https://api.anthropic.com", "x-api-key", false,
                    "https://docs.anthropic.com/en/api/messages", "Claude 原生 Messages 协议（支持 Prompt Caching）"),
            new Preset("gemini", "Google Gemini", "international", "gemini",
                    "https://generativelanguage.googleapis.com", "x-goog-api-key", true,
                    "https://ai.google.dev/api", "Gemini 原生与 OpenAI 兼容端点"),
            new Preset("xai", "xAI (Grok)", "international", "openai-compatible",
                    "https://api.x.ai/v1", "Authorization: Bearer", true,
                    "https://docs.x.ai/api", "Grok 系列模型，OpenAI 兼容"),
            new Preset("openrouter", "OpenRouter", "international", "openai-compatible",
                    "https://openrouter.ai/api/v1", "Authorization: Bearer", true,
                    "https://openrouter.ai/docs/api-reference", "多模型合规聚合网关，OpenAI 兼容"),
            new Preset("mistral", "Mistral AI", "international", "openai-compatible",
                    "https://api.mistral.ai/v1", "Authorization: Bearer", true,
                    "https://docs.mistral.ai/api/", "Mistral / Codestral / Pixtral"),
            new Preset("groq", "Groq", "international", "openai-compatible",
                    "https://api.groq.com/openai/v1", "Authorization: Bearer", true,
                    "https://console.groq.com/docs/openai", "LPU 高速推理，OpenAI 兼容"),
            new Preset("together", "Together AI", "international", "openai-compatible",
                    "https://api.together.xyz/v1", "Authorization: Bearer", true,
                    "https://docs.together.ai/reference", "开源大模型推理与图像生成"),
            new Preset("fireworks", "Fireworks AI", "international", "openai-compatible",
                    "https://api.fireworks.ai/inference/v1", "Authorization: Bearer", true,
                    "https://docs.fireworks.ai/api-reference", "低延迟开源模型推理"),
            new Preset("deepinfra", "DeepInfra", "international", "openai-compatible",
                    "https://api.deepinfra.com/v1/openai", "Authorization: Bearer", true,
                    "https://deepinfra.com/docs/openai_api", "OpenAI 兼容推理接口"),
            new Preset("cerebras", "Cerebras", "international", "openai-compatible",
                    "https://api.cerebras.ai/v1", "Authorization: Bearer", true,
                    "https://inference-docs.cerebras.ai/openai", "超低延迟晶圆级推理"),

            // Domestic (China) official providers
            new Preset("deepseek", "DeepSeek 深度求索", "domestic", "openai-compatible",
                    "https://api.deepseek.com", "Authorization: Bearer", true,
                    "https://api-docs.deepseek.com/", "DeepSeek-V3 / R1，支持上下文缓存"),
            new Preset("aliyun-bailian", "阿里云百炼 (DashScope)", "domestic", "openai-compatible",
                    "https://dashscope.aliyuncs.com/compatible-mode/v1", "Authorization: Bearer", true,
                    "https://help.aliyun.com/zh/model-studio/compatibility-of-openai-with-dashscope", "通义千问 Qwen / QVQ / Wanx"),
            new Preset("volcengine-ark", "火山引擎方舟 (Ark)", "domestic", "openai-compatible",
                    "https://ark.cn-beijing.volces.com/api/v3", "Authorization: Bearer", true,
                    "https://www.volcengine.com/docs/82379/1330626", "豆包 Doubao / DeepSeek 接入点"),
            new Preset("zhipu", "智谱 AI (BigModel)", "domestic", "openai-compatible",
                    "https://open.bigmodel.cn/api/paas/v4", "Authorization: Bearer", true,
                    "https://bigmodel.cn/dev/api", "GLM 系列对话、视觉与向量模型"),
            new Preset("moonshot", "月之暗面 Kimi (Moonshot)", "domestic", "openai-compatible",
                    "https://api.moonshot.cn/v1", "Authorization: Bearer", true,
                    "https://platform.moonshot.cn/docs/api/chat", "Kimi 长上下文模型"),
            new Preset("minimax", "MiniMax", "domestic", "openai-compatible",
                    "https://api.minimax.chat/v1", "Authorization: Bearer", true,
                    "https://platform.minimaxi.com/document/ChatCompletion%20v2", "MiniMax 文本与多模态模型"),
            new Preset("siliconflow", "硅基流动 (SiliconFlow)", "domestic", "openai-compatible",
                    "https://api.siliconflow.cn/v1", "Authorization: Bearer", true,
                    "https://docs.siliconflow.cn/", "开源模型托管、Embedding 与 Rerank"),
            new Preset("hunyuan", "腾讯混元 (Hunyuan)", "domestic", "openai-compatible",
                    "https://api.hunyuan.cloud.tencent.com/v1", "Authorization: Bearer", true,
                    "https://cloud.tencent.com/document/product/1729/111007", "腾讯混元 OpenAI 兼容接口"),
            new Preset("baidu-qianfan", "百度千帆 (Qianfan)", "domestic", "openai-compatible",
                    "https://qianfan.baidubce.com/v2", "Authorization: Bearer", true,
                    "https://cloud.baidu.com/doc/WENXINWORKSHOP/s/Fm2vrveyu", "文心大模型 v2 OpenAI 兼容接口"),
            new Preset("stepfun", "阶跃星辰 (StepFun)", "domestic", "openai-compatible",
                    "https://api.stepfun.com/v1", "Authorization: Bearer", true,
                    "https://platform.stepfun.com/docs/overview/quickstart", "Step 系列多模态与推理模型"),
            new Preset("xfyun-spark", "讯飞星火 (Spark)", "domestic", "openai-compatible",
                    "https://spark-api-open.xf-yun.com/v1", "Authorization: Bearer", false,
                    "https://www.xfyun.cn/doc/spark/HTTP%E8%B0%83%E7%94%A8%E6%96%87%E6%A1%A3.html", "星火认知大模型 OpenAI 兼容接口"),

            // Self-hosted & custom compatible endpoints
            new Preset("ollama", "Ollama (私有部署)", "self-hosted", "openai-compatible",
                    "http://127.0.0.1:11434/v1", "Authorization: Bearer", true,
                    "https://github.com/ollama/ollama/blob/main/docs/openai.md", "需在本地/内网环境启用私有上游白名单"),
            new Preset("vllm", "vLLM (私有部署)", "self-hosted", "openai-compatible",
                    "http://127.0.0.1:8000/v1", "Authorization: Bearer", true,
                    "https://docs.vllm.ai/en/latest/serving/openai_compatible_server.html", "高吞吐私有化推理引擎"),
            new Preset("sglang", "SGLang (私有部署)", "self-hosted", "openai-compatible",
                    "http://127.0.0.1:30000/v1", "Authorization: Bearer", true,
                    "https://docs.sglang.ai/backend/openai_api_completions.html", "RadixAttention 私有化推理引擎"),
            new Preset("openai-compatible", "自定义 OpenAI 兼容端点", "custom", "openai-compatible",
                    "", "Authorization: Bearer", true,
                    "", "任意合规 OpenAI 兼容 API 或私有化网关")
    );

    public static List<Preset> all() {
        return PRESETS;
    }
}
