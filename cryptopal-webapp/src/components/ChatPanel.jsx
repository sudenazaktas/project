import { useEffect, useRef, useState } from 'react';
import { api } from '../api.js';

/**
 * Escapes HTML first, then applies a tiny subset of Markdown (bold, italics,
 * inline code, bullet lists, headings) so Gemini's Markdown answers render
 * nicely without pulling in a full parser dependency.
 */
function renderMarkdown(text) {
  const escaped = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

  const html = escaped
    .replace(/^### (.*)$/gm, '<strong>$1</strong>')
    .replace(/^## (.*)$/gm, '<strong>$1</strong>')
    .replace(/^# (.*)$/gm, '<strong>$1</strong>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/^[-*] (.*)$/gm, '• $1')
    .replace(/\n/g, '<br/>');

  return { __html: html };
}

/**
 * Conversational AI interface backed by the /api/ai/chat endpoint.
 * Shows a typing indicator while waiting for Gemini and renders backend
 * fallback messages (success=false) as visually distinct notices.
 */
export default function ChatPanel() {
  const [messages, setMessages] = useState([
    {
      role: 'ai',
      text: "Hi! I'm your CryptoPal assistant. Ask me about your portfolio, recent transactions, or market trends. 📊",
      success: true,
    },
  ]);
  const [input, setInput] = useState('');
  const [waiting, setWaiting] = useState(false);
  const scrollRef = useRef(null);

  // Keep the newest message visible whenever the conversation grows.
  useEffect(() => {
    scrollRef.current?.scrollTo({ top: scrollRef.current.scrollHeight, behavior: 'smooth' });
  }, [messages, waiting]);

  const send = async (e) => {
    e.preventDefault();
    const question = input.trim();
    if (!question || waiting) return;

    setMessages((m) => [...m, { role: 'user', text: question }]);
    setInput('');
    setWaiting(true);

    try {
      const response = await api.chat(question);
      setMessages((m) => [
        ...m,
        { role: 'ai', text: response.reply, success: response.success },
      ]);
    } catch (err) {
      // Transport-level failure (backend down, session expired, ...)
      setMessages((m) => [...m, { role: 'ai', text: err.message, success: false }]);
    } finally {
      setWaiting(false);
    }
  };

  return (
    <div className="chat-panel">
      <div className="chat-messages" ref={scrollRef}>
        {messages.map((msg, i) => (
          <div
            key={i}
            className={`chat-bubble ${msg.role} ${msg.success === false ? 'fallback' : ''}`}
          >
            {msg.role === 'ai' ? (
              <span dangerouslySetInnerHTML={renderMarkdown(msg.text)} />
            ) : (
              msg.text
            )}
          </div>
        ))}

        {/* Typing indicator while the LLM call is in flight */}
        {waiting && (
          <div className="chat-bubble ai typing">
            <span className="spinner" /> Thinking…
          </div>
        )}
      </div>

      <form className="chat-input-row" onSubmit={send}>
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="e.g. How is my portfolio doing today?"
          disabled={waiting}
        />
        <button type="submit" className="btn btn-primary" disabled={waiting || !input.trim()}>
          Send
        </button>
      </form>
    </div>
  );
}
