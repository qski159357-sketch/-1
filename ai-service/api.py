"""
智能客服私有化大模型接口服务 (对应 PPT 第119-120页 ChatGLM-6B api.py)
- 端口: 8000
- 协议: POST /  Body: {"prompt": "...", "history": []}
- 返回: {"response": "...", "history": [...], "status": 200, "time": "..."}
- 自动适配: 若检测到 NVIDIA GPU 且存在 /export/data/glm/THUDM/chatglm-6b-int4 模型目录，
  则按 PPT 加载真实 ChatGLM-6B 模型；否则自动以校园用餐知识库模式提供毫秒级响应。
"""
import datetime
import os
from typing import Any, List, Optional
from fastapi import FastAPI, Request
import uvicorn

app = FastAPI(title="Campus Dining AI Customer Service (ChatGLM-6B Compatible)")

MODEL_PATH = os.environ.get("CHATGLM_MODEL_PATH", "/export/data/glm/THUDM/chatglm-6b-int4")
tokenizer = None
model = None
MODE = "campus-kb-fallback"


def try_load_chatglm():
    global tokenizer, model, MODE
    if os.path.isdir(MODEL_PATH):
        try:
            import torch
            from transformers import AutoTokenizer, AutoModel

            if torch.cuda.is_available():
                tokenizer = AutoTokenizer.from_pretrained(MODEL_PATH, trust_remote_code=True)
                model = AutoModel.from_pretrained(MODEL_PATH, trust_remote_code=True).half().cuda()
                model = model.eval()
                MODE = "chatglm-6b-int4-cuda"
        except Exception as exc:
            MODE = f"campus-kb-fallback (gpu-load-skipped: {exc})"


def campus_kb_reply(prompt: str) -> str:
    p = prompt.lower()
    if any(k in p for k in ["减脂", "沙拉", "轻食", "健康", "低脂"]):
        return (
            "推荐【第二食堂 · 禾风小筑】1F 轻食能量站的「炙烤鸡胸肉藜麦沙拉碗」(¥19.00，评分 4.92)，"
            "低脂高蛋白，可搭配油醋汁或焙煎芝麻酱；还可配一杯 2F 校园茶咖的「生椰拿铁」(¥9.90)。"
        )
    if any(k in p for k in ["夜宵", "宵夜", "三食堂", "关门", "营业", "几点"]):
        return (
            "各食堂营业时间如下：\n"
            "• 第一食堂 · 味央食府：06:30 - 21:30\n"
            "• 第二食堂 · 禾风小筑：07:00 - 22:00\n"
            "• 第三食堂 · 夜市食集：10:30 - 23:30（宵夜推荐烤冷面、过桥肥牛砂锅米线，支持宿舍楼直达配送）"
        )
    if any(k in p for k in ["配送", "外卖", "多久", "骑手", "运费", "催单"]):
        return (
            "校园外卖由勤工助学同学与校园专送骑手共同配送：\n"
            "• 配送费：一/二食堂 ¥2.00，三食堂 ¥2.50（选择「到店自取」免配送费）\n"
            "• 平均送达：20 - 28 分钟，可在「我的外卖配送」页面实时查看骑手电话与配送进度。"
        )
    if any(k in p for k in ["推荐", "好吃", "热门", "招牌", "菜单"]):
        return (
            "今日校园热销 TOP3 推荐：\n"
            "1. 第二食堂 · 生椰拿铁 / 满杯鲜橙 (¥9.90，月销 920)\n"
            "2. 第三食堂 · 秘制烤冷面加肠加蛋 (¥10.50，月销 835)\n"
            "3. 第一食堂 · 秘制大块牛肉拉面 (¥14.00，月销 790) & 招牌农家小炒肉盖饭 (¥15.00)"
        )
    return (
        f"你好！我是智膳校园智能客服助手（当前运行模式：{MODE}）。\n"
        "你可以向我咨询：\n"
        "1) 食堂营业时间与窗口位置\n"
        "2) 热门菜品/减脂轻食/宵夜推荐\n"
        "3) 校园外卖配送费、预计送达时间与订单追踪"
    )


@app.on_event("startup")
def on_startup():
    try_load_chatglm()


@app.get("/health")
def health():
    return {"status": "UP", "mode": MODE, "model_path": MODEL_PATH}


@app.post("/")
async def create_item(request: Request):
    body: dict[str, Any] = await request.json()
    prompt: str = str(body.get("prompt", "")).strip()
    history: List[Any] = body.get("history") or []
    max_length: Optional[int] = body.get("max_length")
    top_p: Optional[float] = body.get("top_p")
    temperature: Optional[float] = body.get("temperature")

    if model is not None and tokenizer is not None:
        response, history = model.chat(
            tokenizer,
            prompt,
            history=history,
            max_length=max_length or 2048,
            top_p=top_p or 0.7,
            temperature=temperature or 0.95,
        )
    else:
        response = campus_kb_reply(prompt)
        history = list(history) + [[prompt, response]]

    now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    return {
        "response": response,
        "history": history,
        "status": 200,
        "time": now,
        "mode": MODE,
    }


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000, workers=1)
