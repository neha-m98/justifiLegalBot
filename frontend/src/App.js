import React, { useState, useEffect, useRef } from 'react';

function App() {
  const [messages, setMessages] = useState([
    { 
      id: 1,
      sender: 'bot', 
      text: '🤖 **Welcome to JustiFi Legal AI Assistant**\n\nI\'m your intelligent legal analysis assistant powered by distributed Akka clusters and AI. I can help you with:\n\n**🗣️ General Conversation:**\n• Greetings and casual chat\n• Time and date queries\n• Help and capabilities information\n\n**⚖️ Legal Analysis:**\n• **📖 Explain** - Break down complex legal language\n• **📋 Summarize** - Extract key points and obligations\n• **⚠️ Risk Analysis** - Identify potential legal issues\n• **❓ FAQ Generation** - Answer common questions\n• **🔍 Vector Search** - Find similar clauses\n\n**💡 How to use:**\nJust type naturally! Say "hello", ask "what time is it", or paste any legal clause for analysis.\n\nWhat would you like to do today?',
      timestamp: new Date()
    }
  ]);
  const [input, setInput] = useState('');
  const [functionality, setFunctionality] = useState('explain');
  const [useVectorSearch, setUseVectorSearch] = useState(false);
  const messagesEndRef = useRef(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isInputFocused, setIsInputFocused] = useState(false);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const inputRef = useRef(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const sendMessage = async () => {
    if (!input.trim()) return;
    
    const userMessage = { 
      id: Date.now(), 
      sender: 'user', 
      text: input.trim(),
      timestamp: new Date()
    };
    
    setMessages(prev => [...prev, userMessage]);
    const currentInput = input;
    setInput('');
    setIsLoading(true);

    try {
      // Use chat endpoint for general conversation, analyze-clause-enhanced for legal analysis
      const isGeneralQuery = ['hello', 'what time is it', 'what can you do', 'thank you', 'hi', 'hey'].includes(currentInput.toLowerCase());
      const endpoint = isGeneralQuery ? '/chat' : '/analyze-clause-enhanced';
      const requestBody = isGeneralQuery 
        ? JSON.stringify({ query: currentInput })
        : JSON.stringify({ query: currentInput, functionality: functionality });
      
      const response = await fetch(`http://localhost:8080${endpoint}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: requestBody
      });
      
      if (!response.ok) {
        throw new Error(`Server error: ${response.status}`);
      }
      
      const data = await response.json();
      const formattedText = formatResponseText(data.answer || 'Sorry, no response received.');
      
      const botMessage = { 
        id: Date.now() + 1, 
        sender: 'bot', 
        text: formattedText,
        timestamp: new Date(),
        functionality: functionality,
        similarClauses: data.similarClauses || [],
        vectorEnhanced: useVectorSearch
      };
      
      setMessages(prev => [...prev, botMessage]);
    } catch (error) {
      const errorMessage = { 
        id: Date.now() + 1, 
        sender: 'bot', 
        text: `❌ **Error**: ${error.message}\n\nPlease check if the server is running and try again.`,
        timestamp: new Date(),
        isError: true
      };
      setMessages(prev => [...prev, errorMessage]);
    } finally {
      setIsLoading(false);
      inputRef.current?.focus();
    }
  };

  const formatResponseText = (text) => {
    return text
      .replace(/(\d+\.)\s+/g, '\n$1 ')
      .replace(/•\s+/g, '\n• ')
      .replace(/-\s+/g, '\n• ')
      .replace(/([A-Z][^:]*:)/g, '\n$1')
      .replace(/(🔴|🟡|⚪)/g, '\n$1')
      .replace(/(Q\d+:)/g, '\n$1')
      .replace(/(A\d+:)/g, '\n$1')
      .replace(/\*\*(.*?)\*\*/g, '**$1**')
      .replace(/\n\s*\n\s*\n/g, '\n\n')
      .trim();
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      sendMessage();
    }
  };

  const clearChat = () => {
    setMessages([{
      id: 1,
      sender: 'bot', 
      text: '⚖️ **Chat Reset**\n\nReady for your next legal analysis. What clause would you like me to examine?',
      timestamp: new Date()
    }]);
  };

  const handleQuickAction = (action) => {
    // Create user message directly
    const userMessage = { 
      id: Date.now(), 
      sender: 'user', 
      text: action.query,
      timestamp: new Date()
    };
    
    setMessages(prev => [...prev, userMessage]);
    setIsLoading(true);

    // Use chat endpoint for general conversation, analyze-clause-enhanced for legal analysis
    const isGeneralQuery = ['hello', 'what time is it', 'what can you do', 'thank you'].includes(action.query.toLowerCase());
    const endpoint = isGeneralQuery ? '/chat' : '/analyze-clause-enhanced';
    const requestBody = isGeneralQuery 
      ? JSON.stringify({ query: action.query })
      : JSON.stringify({ query: action.query, functionality: functionality });
    
    // Send the request directly
    fetch(`http://localhost:8080${endpoint}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: requestBody
    })
    .then(response => {
      if (!response.ok) {
        throw new Error(`Server error: ${response.status}`);
      }
      return response.json();
    })
    .then(data => {
      const formattedText = formatResponseText(data.answer || 'Sorry, no response received.');
      
      const botMessage = { 
        id: Date.now() + 1, 
        sender: 'bot', 
        text: formattedText,
        timestamp: new Date(),
        functionality: functionality,
        similarClauses: data.similarClauses || [],
        vectorEnhanced: useVectorSearch
      };
      
      setMessages(prev => [...prev, botMessage]);
    })
    .catch(error => {
      const errorMessage = { 
        id: Date.now() + 1, 
        sender: 'bot', 
        text: `❌ **Error**: ${error.message}\n\nPlease check if the server is running and try again.`,
        timestamp: new Date(),
        isError: true
      };
      setMessages(prev => [...prev, errorMessage]);
    })
    .finally(() => {
      setIsLoading(false);
      inputRef.current?.focus();
    });
  };

  const functionalities = [
    { id: 'explain', label: '📖 Explain', desc: 'Simple breakdown', icon: '⚖️', gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' },
    { id: 'summarize', label: '📋 Summarize', desc: 'Key points', icon: '📄', gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)' },
    { id: 'risk-detect', label: '⚠️ Risk Analysis', desc: 'Identify issues', icon: '🔍', gradient: 'linear-gradient(135deg, #ffecd2 0%, #fcb69f 100%)' },
    { id: 'faq', label: '❓ FAQ', desc: 'Common questions', icon: '💬', gradient: 'linear-gradient(135deg, #a8edea 0%, #fed6e3 100%)' }
  ];

  const quickActions = [
    { id: 'hello', label: '👋 Say Hello', query: 'hello', icon: '🤖' },
    { id: 'time', label: '⏰ What Time?', query: 'what time is it', icon: '🕐' },
    { id: 'help', label: '❓ What Can You Do?', query: 'what can you do', icon: '💡' },
    { id: 'thanks', label: '🙏 Thank You', query: 'thank you', icon: '😊' }
  ];

  const renderMessage = (msg) => {
    const isUser = msg.sender === 'user';
    const isError = msg.isError;
    
    return (
      <div key={msg.id} style={{
        ...styles.messageContainer,
        justifyContent: isUser ? 'flex-end' : 'flex-start'
      }}>
        <div style={{
          ...styles.message,
          ...(isUser ? styles.userMessage : styles.botMessage),
          ...(isError ? styles.errorMessage : {})
        }}>
          {!isUser && (
            <div style={styles.botHeader}>
              <div style={styles.botAvatar}>⚖️</div>
              <div style={styles.botInfo}>
                <span style={styles.botName}>JustiFi AI</span>
                {msg.functionality && (
                  <span style={styles.functionality}>
                    {functionalities.find(f => f.id === msg.functionality)?.label}
                    {msg.vectorEnhanced && ' + 🔍 Vector Search'}
                  </span>
                )}
              </div>
            </div>
          )}
          
          <div style={styles.messageText}>
            {formatMessageContent(msg.text)}
          </div>
          
          {msg.similarClauses && msg.similarClauses.length > 0 && (
            <div style={styles.similarClauses}>
              <div style={styles.similarHeader}>🔍 Similar Clauses Found:</div>
              {msg.similarClauses.slice(0, 2).map((clause, idx) => (
                <div key={idx} style={styles.similarClause}>
                  <div style={styles.similarity}>
                    {Math.round(clause.similarity * 100)}% match
                  </div>
                  <div style={styles.clauseText}>
                    {clause.clauseText.substring(0, 100)}...
                  </div>
                </div>
              ))}
            </div>
          )}
          
          <div style={styles.timestamp}>
            {msg.timestamp.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
          </div>
        </div>
      </div>
    );
  };

  const formatMessageContent = (text) => {
    const lines = text.split('\n');
    const formattedLines = lines.map((line, lineIdx) => {
      if (line.trim().endsWith(':') && line.trim().length < 50) {
        return (
          <div key={lineIdx} style={styles.sectionHeader}>
            {line.trim()}
          </div>
        );
      }
      
      if (line.trim().startsWith('•') || line.trim().startsWith('-')) {
        return (
          <div key={lineIdx} style={styles.bulletPoint}>
            <span style={styles.bullet}>•</span>
            <span style={styles.bulletText}>{line.trim().substring(1).trim()}</span>
          </div>
        );
      }
      
      if (/^\d+\./.test(line.trim())) {
        const match = line.trim().match(/^(\d+)\.\s*(.*)/);
        if (match) {
          return (
            <div key={lineIdx} style={styles.numberedPoint}>
              <span style={styles.number}>{match[1]}.</span>
              <span style={styles.numberedText}>{match[2]}</span>
            </div>
          );
        }
      }
      
      if (line.includes('🔴') || line.includes('🟡') || line.includes('⚪')) {
        return (
          <div key={lineIdx} style={styles.riskLevel}>
            {line}
          </div>
        );
      }
      
      if (line.trim().startsWith('Q') && /^Q\d+:/.test(line.trim())) {
        return (
          <div key={lineIdx} style={styles.faqQuestion}>
            {line.trim()}
          </div>
        );
      }
      
      if (line.trim().startsWith('A') && /^A\d+:/.test(line.trim())) {
        return (
          <div key={lineIdx} style={styles.faqAnswer}>
            {line.trim()}
          </div>
        );
      }
      
      if (line.includes('**')) {
        const parts = line.split(/(\*\*.*?\*\*)/g);
        return (
          <div key={lineIdx} style={styles.paragraph}>
            {parts.map((part, partIdx) => {
              if (part.startsWith('**') && part.endsWith('**')) {
                return (
                  <strong key={partIdx} style={styles.boldText}>
                    {part.slice(2, -2)}
                  </strong>
                );
              }
              return part;
            })}
          </div>
        );
      }
      
      if (line.trim().length > 0) {
        return (
          <div key={lineIdx} style={styles.paragraph}>
            {line}
          </div>
        );
      }
      
      return <div key={lineIdx} style={styles.emptyLine}></div>;
    });
    
    return <div style={styles.formattedContent}>{formattedLines}</div>;
  };

  return (
    <div style={styles.app}>
      {/* Animated Background */}
      <div style={styles.backgroundAnimation}>
        <div style={styles.floatingShape}></div>
        <div style={styles.floatingShape2}></div>
        <div style={styles.floatingShape3}></div>
      </div>

      {/* Sidebar */}
      <div style={{...styles.sidebar, ...(sidebarOpen ? styles.sidebarOpen : {})}}>
        <div style={styles.sidebarHeader}>
          <div style={styles.logo}>
            <span style={styles.logoIcon}>⚖️</span>
            <span style={styles.logoText}>JustiFi</span>
          </div>
          <button 
            style={styles.sidebarToggle}
            onClick={() => setSidebarOpen(!sidebarOpen)}
          >
            {sidebarOpen ? '←' : '→'}
          </button>
        </div>
        
        {sidebarOpen && (
          <>
            <button style={styles.newChatButton} onClick={clearChat}>
              ✨ New Analysis
            </button>
            
            <div style={styles.sidebarSection}>
              <h4 style={styles.sectionTitle}>Quick Actions</h4>
              {quickActions.map(action => (
                <div 
                  key={action.id} 
                  style={styles.sidebarItem}
                  onClick={() => handleQuickAction(action)}
                >
                  <span>{action.label}</span>
                  <span style={styles.itemDesc}>{action.query}</span>
                </div>
              ))}
            </div>
            
            <div style={styles.sidebarSection}>
              <h4 style={styles.sectionTitle}>Analysis Types</h4>
              {functionalities.map(func => (
                <div 
                  key={func.id} 
                  style={{
                    ...styles.sidebarItem,
                    ...(functionality === func.id ? styles.sidebarItemActive : {})
                  }}
                  onClick={() => setFunctionality(func.id)}
                >
                  <span>{func.label}</span>
                  <span style={styles.itemDesc}>{func.desc}</span>
                </div>
              ))}
            </div>
            
            <div style={styles.sidebarSection}>
              <div style={styles.vectorToggle}>
                <label style={styles.toggleLabel}>
                  <input
                    type="checkbox"
                    checked={useVectorSearch}
                    onChange={(e) => setUseVectorSearch(e.target.checked)}
                    style={styles.checkbox}
                  />
                  <span style={styles.toggleText}>
                    🔍 Vector Search
                    <div style={styles.toggleDesc}>Find similar clauses</div>
                  </span>
                </label>
              </div>
            </div>
          </>
        )}
      </div>

      {/* Main Content */}
      <div style={styles.main}>
        <div style={styles.header}>
          {!sidebarOpen && (
            <button 
              style={styles.menuButton}
              onClick={() => setSidebarOpen(true)}
            >
              ☰
            </button>
          )}
          <h1 style={styles.title}>Legal Clause Analysis</h1>
          <div style={styles.headerRight}>
            <span style={styles.mode}>
              {functionalities.find(f => f.id === functionality)?.label}
            </span>
            {useVectorSearch && (
              <span style={styles.vectorIndicator}>
                🔍 Vector Search Active
              </span>
            )}
          </div>
        </div>

        {/* Chat Area */}
        <div style={styles.chatArea}>
          <div style={styles.messagesContainer}>
            {messages.map(renderMessage)}
            
            {isLoading && (
              <div style={styles.messageContainer}>
                <div style={{...styles.message, ...styles.botMessage}}>
                  <div style={styles.botHeader}>
                    <div style={styles.botAvatar}>⚖️</div>
                    <div style={styles.botInfo}>
                      <span style={styles.botName}>JustiFi AI</span>
                      <span style={styles.functionality}>Analyzing...</span>
                    </div>
                  </div>
                  <div style={styles.loadingAnimation}>
                    <div style={styles.typingDot}></div>
                    <div style={styles.typingDot}></div>
                    <div style={styles.typingDot}></div>
                  </div>
                </div>
              </div>
            )}
            
            <div ref={messagesEndRef} />
          </div>
        </div>

        {/* Input Area */}
        <div style={styles.inputArea}>
          <div style={styles.inputContainer}>
            <div style={styles.quickActions}>
              <span style={styles.quickActionsLabel}>Quick Actions:</span>
              {quickActions.map(action => (
                <button
                  key={action.id}
                  style={styles.quickActionButton}
                  onClick={() => handleQuickAction(action)}
                >
                  {action.icon} {action.label}
                </button>
              ))}
            </div>
            
            <div style={styles.functionChips}>
              {functionalities.map(func => (
                <button
                  key={func.id}
                  style={{
                    ...styles.chip,
                    ...(functionality === func.id ? {
                      ...styles.chipActive,
                      background: func.gradient
                    } : {})
                  }}
                  onClick={() => setFunctionality(func.id)}
                >
                  {func.label}
                </button>
              ))}
              
              {/* Vector Search Toggle */}
              <button
                style={{
                  ...styles.chip,
                  ...(useVectorSearch ? {
                    ...styles.chipActive,
                    background: 'linear-gradient(135deg, #10b981 0%, #059669 100%)'
                  } : {})
                }}
                onClick={() => setUseVectorSearch(!useVectorSearch)}
              >
                🔍 Vector Search {useVectorSearch ? '✓' : ''}
              </button>
            </div>
            
            <div style={styles.inputWrapper}>
              <textarea
                ref={inputRef}
                style={{
                  ...styles.textarea,
                  ...(isInputFocused ? styles.textareaFocused : {})
                }}
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={handleKeyDown}
                onFocus={() => setIsInputFocused(true)}
                onBlur={() => setIsInputFocused(false)}
                placeholder="Paste your legal clause here for analysis..."
                rows={3}
                disabled={isLoading}
              />
              
              <button 
                style={{
                  ...styles.sendButton,
                  ...(input.trim() && !isLoading ? styles.sendButtonActive : {})
                }}
                onClick={sendMessage} 
                disabled={!input.trim() || isLoading}
              >
                {isLoading ? '⏳' : '🚀'}
              </button>
            </div>
            
            <div style={styles.inputFooter}>
              <span style={styles.hint}>
                💡 Tip: Try different analysis types for comprehensive insights
              </span>
              {useVectorSearch && (
                <span style={styles.vectorBadge}>🔍 Vector Search Enabled</span>
              )}
            </div>
          </div>
        </div>
      </div>

      <style>
        {`
          @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap');
          
          @keyframes typing {
            0%, 60%, 100% { opacity: 0.3; }
            30% { opacity: 1; }
          }
          
          @keyframes slideIn {
            from { transform: translateX(-100%); opacity: 0; }
            to { transform: translateX(0); opacity: 1; }
          }
          
          @keyframes fadeIn {
            from { opacity: 0; transform: translateY(10px); }
            to { opacity: 1; transform: translateY(0); }
          }

          @keyframes gradientShift {
            0% { background-position: 0% 50%; }
            50% { background-position: 100% 50%; }
            100% { background-position: 0% 50%; }
          }

          @keyframes float {
            0%, 100% { transform: translateY(0px) rotate(0deg); }
            50% { transform: translateY(-20px) rotate(180deg); }
          }

          @keyframes pulse {
            0%, 100% { opacity: 0.5; transform: scale(1); }
            50% { opacity: 0.8; transform: scale(1.1); }
          }

          .quickActionButton:hover {
            background: linear-gradient(135deg, rgba(102, 126, 234, 0.2) 0%, rgba(118, 75, 162, 0.2) 100%) !important;
            border-color: #667eea !important;
            transform: scale(1.05) !important;
          }

          * {
            box-sizing: border-box;
          }
          
          body {
            margin: 0;
            font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
            background: linear-gradient(-45deg, #0f0f23, #1a1a2e, #16213e, #0f3460);
            background-size: 400% 400%;
            animation: gradientShift 20s ease infinite;
            overflow: hidden;
            color: #ffffff;
          }
        `}
      </style>
    </div>
  );
}

const styles = {
  app: {
    display: 'flex',
    height: '100vh',
    fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
    position: 'relative',
    overflow: 'hidden',
  },

  // Animated Background
  backgroundAnimation: {
    position: 'absolute',
    top: 0,
    left: 0,
    width: '100%',
    height: '100%',
    overflow: 'hidden',
    zIndex: -1,
  },
  floatingShape: {
    position: 'absolute',
    top: '10%',
    right: '10%',
    width: '200px',
    height: '200px',
    background: 'linear-gradient(45deg, rgba(102, 126, 234, 0.1), rgba(118, 75, 162, 0.1))',
    borderRadius: '50%',
    animation: 'float 6s ease-in-out infinite',
  },
  floatingShape2: {
    position: 'absolute',
    bottom: '20%',
    left: '5%',
    width: '150px',
    height: '150px',
    background: 'linear-gradient(45deg, rgba(240, 147, 251, 0.1), rgba(245, 87, 108, 0.1))',
    borderRadius: '30% 70% 70% 30% / 30% 30% 70% 70%',
    animation: 'float 8s ease-in-out infinite reverse',
  },
  floatingShape3: {
    position: 'absolute',
    top: '60%',
    right: '20%',
    width: '100px',
    height: '100px',
    background: 'linear-gradient(45deg, rgba(168, 237, 234, 0.1), rgba(254, 214, 227, 0.1))',
    borderRadius: '50%',
    animation: 'pulse 4s ease-in-out infinite',
  },
  
  // Sidebar Styles
  sidebar: {
    width: '80px',
    background: 'linear-gradient(180deg, rgba(26, 26, 46, 0.95) 0%, rgba(22, 33, 62, 0.95) 50%, rgba(15, 52, 96, 0.95) 100%)',
    borderRight: '1px solid rgba(102, 126, 234, 0.2)',
    transition: 'width 0.3s ease',
    overflow: 'hidden',
    display: 'flex',
    flexDirection: 'column',
    zIndex: 1000,
    boxShadow: '2px 0 20px rgba(0,0,0,0.5)',
    backdropFilter: 'blur(20px)',
  },
  sidebarOpen: {
    width: '320px',
  },
  sidebarHeader: {
    padding: '20px',
    borderBottom: '1px solid rgba(102, 126, 234, 0.2)',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    background: 'linear-gradient(135deg, rgba(102, 126, 234, 0.2) 0%, rgba(118, 75, 162, 0.2) 100%)',
    backdropFilter: 'blur(10px)',
  },
  logo: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
  },
  logoIcon: {
    fontSize: '28px',
    filter: 'drop-shadow(0 4px 8px rgba(102, 126, 234, 0.5))',
    animation: 'pulse 2s ease-in-out infinite',
  },
  logoText: {
    fontSize: '22px',
    fontWeight: '700',
    color: '#ffffff',
    whiteSpace: 'nowrap',
    textShadow: '0 2px 8px rgba(102, 126, 234, 0.5)',
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    WebkitBackgroundClip: 'text',
    WebkitTextFillColor: 'transparent',
    backgroundClip: 'text',
  },
  sidebarToggle: {
    background: 'rgba(102, 126, 234, 0.2)',
    border: '1px solid rgba(102, 126, 234, 0.3)',
    color: '#ffffff',
    fontSize: '18px',
    cursor: 'pointer',
    padding: '10px',
    borderRadius: '12px',
    transition: 'all 0.3s',
    backdropFilter: 'blur(10px)',
    boxShadow: '0 4px 15px rgba(102, 126, 234, 0.3)',
  },
  newChatButton: {
    margin: '20px',
    padding: '14px 18px',
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    color: 'white',
    border: 'none',
    borderRadius: '16px',
    cursor: 'pointer',
    fontSize: '14px',
    fontWeight: '600',
    transition: 'all 0.3s',
    boxShadow: '0 8px 25px rgba(102, 126, 234, 0.4)',
    backdropFilter: 'blur(10px)',
  },
  sidebarSection: {
    padding: '0 20px',
    marginBottom: '24px',
  },
  sectionTitle: {
    color: '#a8b2d1',
    fontSize: '12px',
    fontWeight: '600',
    textTransform: 'uppercase',
    letterSpacing: '1px',
    margin: '0 0 16px 0',
  },
  sidebarItem: {
    padding: '14px 0',
    cursor: 'pointer',
    borderRadius: '12px',
    transition: 'all 0.3s',
    color: '#e2e8f0',
    fontSize: '14px',
    display: 'flex',
    flexDirection: 'column',
    gap: '4px',
  },
  sidebarItemActive: {
    background: 'linear-gradient(135deg, rgba(102, 126, 234, 0.3) 0%, rgba(118, 75, 162, 0.3) 100%)',
    color: '#ffffff',
    padding: '14px',
    margin: '0 -14px',
    boxShadow: '0 8px 25px rgba(102, 126, 234, 0.3)',
    backdropFilter: 'blur(10px)',
  },
  itemDesc: {
    fontSize: '12px',
    color: '#94a3b8',
  },
  vectorToggle: {
    marginTop: '20px',
  },
  toggleLabel: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
    cursor: 'pointer',
    color: '#e2e8f0',
  },
  checkbox: {
    width: '18px',
    height: '18px',
    accentColor: '#667eea',
  },
  toggleText: {
    fontSize: '14px',
    display: 'flex',
    flexDirection: 'column',
    gap: '4px',
  },
  toggleDesc: {
    fontSize: '12px',
    color: '#94a3b8',
  },
  
  // Main Content Styles
  main: {
    flex: 1,
    display: 'flex',
    flexDirection: 'column',
    background: 'linear-gradient(135deg, rgba(15, 15, 35, 0.8) 0%, rgba(26, 26, 46, 0.8) 100%)',
    overflow: 'hidden',
    backdropFilter: 'blur(20px)',
  },
  header: {
    padding: '20px 24px',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.9) 0%, rgba(22, 33, 62, 0.9) 100%)',
    borderBottom: '1px solid rgba(102, 126, 234, 0.2)',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    boxShadow: '0 8px 32px rgba(0,0,0,0.3)',
    backdropFilter: 'blur(20px)',
  },
  menuButton: {
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    border: 'none',
    fontSize: '20px',
    cursor: 'pointer',
    padding: '12px',
    borderRadius: '12px',
    color: '#ffffff',
    transition: 'all 0.3s',
    boxShadow: '0 8px 25px rgba(102, 126, 234, 0.4)',
  },
  title: {
    margin: 0,
    fontSize: '24px',
    fontWeight: '700',
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    WebkitBackgroundClip: 'text',
    WebkitTextFillColor: 'transparent',
    backgroundClip: 'text',
    textShadow: '0 4px 8px rgba(102, 126, 234, 0.3)',
  },
  headerRight: {
    display: 'flex',
    alignItems: 'center',
    gap: '16px',
  },
  mode: {
    fontSize: '14px',
    color: '#667eea',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.8) 0%, rgba(22, 33, 62, 0.8) 100%)',
    padding: '10px 18px',
    borderRadius: '24px',
    fontWeight: '600',
    border: '1px solid rgba(102, 126, 234, 0.3)',
    backdropFilter: 'blur(10px)',
  },
  vectorIndicator: {
    fontSize: '14px',
    color: '#ffffff',
    background: 'linear-gradient(135deg, #10b981 0%, #059669 100%)',
    padding: '10px 18px',
    borderRadius: '24px',
    fontWeight: '600',
    marginLeft: '12px',
    boxShadow: '0 4px 15px rgba(16, 185, 129, 0.4)',
    animation: 'pulse 2s ease-in-out infinite',
  },
  
  // Chat Area Styles
  chatArea: {
    flex: 1,
    overflow: 'hidden',
    display: 'flex',
    flexDirection: 'column',
  },
  messagesContainer: {
    flex: 1,
    overflowY: 'auto',
    padding: '24px',
    display: 'flex',
    flexDirection: 'column',
    gap: '20px',
  },
  messageContainer: {
    display: 'flex',
    animation: 'fadeIn 0.4s ease-out',
  },
  message: {
    maxWidth: '85%',
    borderRadius: '24px',
    padding: '24px',
    fontSize: '15px',
    lineHeight: 1.7,
    position: 'relative',
    boxShadow: '0 12px 40px rgba(0,0,0,0.3)',
    backdropFilter: 'blur(10px)',
  },
  userMessage: {
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    color: 'white',
    marginLeft: 'auto',
    borderBottomRightRadius: '12px',
    boxShadow: '0 12px 40px rgba(102, 126, 234, 0.4)',
  },
  botMessage: {
    background: 'linear-gradient(135deg, rgba(255, 255, 255, 0.1) 0%, rgba(255, 255, 255, 0.05) 100%)',
    color: '#ffffff',
    border: '1px solid rgba(102, 126, 234, 0.2)',
    borderBottomLeftRadius: '12px',
  },
  errorMessage: {
    background: 'linear-gradient(135deg, rgba(239, 68, 68, 0.2) 0%, rgba(220, 38, 38, 0.2) 100%)',
    borderColor: '#ef4444',
    color: '#fca5a5',
  },
  botHeader: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
    marginBottom: '16px',
    paddingBottom: '12px',
    borderBottom: '1px solid rgba(102, 126, 234, 0.2)',
  },
  botAvatar: {
    width: '40px',
    height: '40px',
    borderRadius: '50%',
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    fontSize: '16px',
    boxShadow: '0 8px 25px rgba(102, 126, 234, 0.4)',
    animation: 'pulse 2s ease-in-out infinite',
  },
  botInfo: {
    display: 'flex',
    flexDirection: 'column',
    gap: '4px',
  },
  botName: {
    fontSize: '14px',
    fontWeight: '700',
    color: '#ffffff',
  },
  functionality: {
    fontSize: '12px',
    color: '#667eea',
    fontWeight: '600',
  },
  messageText: {
    whiteSpace: 'pre-wrap',
    wordBreak: 'break-word',
  },
  formattedContent: {
    display: 'flex',
    flexDirection: 'column',
    gap: '12px',
  },
  sectionHeader: {
    fontSize: '18px',
    fontWeight: '700',
    color: '#ffffff',
    marginTop: '20px',
    marginBottom: '12px',
    paddingBottom: '8px',
    borderBottom: '3px solid #667eea',
    textShadow: '0 2px 4px rgba(102, 126, 234, 0.3)',
  },
  bulletPoint: {
    display: 'flex',
    alignItems: 'flex-start',
    gap: '12px',
    marginLeft: '8px',
  },
  bullet: {
    color: '#667eea',
    fontSize: '18px',
    fontWeight: 'bold',
    marginTop: '2px',
    flexShrink: 0,
    textShadow: '0 2px 4px rgba(102, 126, 234, 0.3)',
  },
  bulletText: {
    flex: 1,
    lineHeight: 1.6,
  },
  numberedPoint: {
    display: 'flex',
    alignItems: 'flex-start',
    gap: '12px',
    marginLeft: '8px',
  },
  number: {
    color: '#667eea',
    fontSize: '16px',
    fontWeight: '700',
    marginTop: '2px',
    flexShrink: 0,
    minWidth: '24px',
    textShadow: '0 2px 4px rgba(102, 126, 234, 0.3)',
  },
  numberedText: {
    flex: 1,
    lineHeight: 1.6,
  },
  riskLevel: {
    padding: '12px 16px',
    borderRadius: '12px',
    margin: '8px 0',
    fontSize: '15px',
    fontWeight: '600',
    background: 'rgba(102, 126, 234, 0.1)',
    border: '1px solid rgba(102, 126, 234, 0.2)',
  },
  faqQuestion: {
    fontSize: '16px',
    fontWeight: '700',
    color: '#ffffff',
    marginTop: '20px',
    marginBottom: '12px',
    padding: '12px 16px',
    backgroundColor: 'rgba(102, 126, 234, 0.15)',
    borderRadius: '12px',
    borderLeft: '4px solid #667eea',
    boxShadow: '0 4px 15px rgba(102, 126, 234, 0.2)',
  },
  faqAnswer: {
    fontSize: '15px',
    lineHeight: 1.7,
    marginBottom: '20px',
    padding: '12px 16px',
    backgroundColor: 'rgba(16, 185, 129, 0.1)',
    borderRadius: '12px',
    borderLeft: '4px solid #10b981',
    boxShadow: '0 4px 15px rgba(16, 185, 129, 0.2)',
  },
  paragraph: {
    fontSize: '15px',
    lineHeight: 1.7,
    marginBottom: '12px',
  },
  emptyLine: {
    height: '12px',
  },
  boldText: {
    fontWeight: '700',
    color: '#667eea',
    textShadow: '0 2px 4px rgba(102, 126, 234, 0.3)',
  },
  timestamp: {
    fontSize: '12px',
    color: '#94a3b8',
    marginTop: '12px',
    textAlign: 'right',
  },
  similarClauses: {
    marginTop: '20px',
    padding: '20px',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.8) 0%, rgba(22, 33, 62, 0.8) 100%)',
    borderRadius: '16px',
    border: '1px solid rgba(102, 126, 234, 0.2)',
    backdropFilter: 'blur(10px)',
  },
  similarHeader: {
    fontSize: '14px',
    fontWeight: '700',
    color: '#667eea',
    marginBottom: '12px',
    textShadow: '0 2px 4px rgba(102, 126, 234, 0.3)',
  },
  similarClause: {
    padding: '16px',
    background: 'linear-gradient(135deg, rgba(255, 255, 255, 0.05) 0%, rgba(255, 255, 255, 0.02) 100%)',
    borderRadius: '12px',
    marginBottom: '12px',
    fontSize: '13px',
    border: '1px solid rgba(102, 126, 234, 0.1)',
  },
  similarity: {
    color: '#10b981',
    fontWeight: '600',
    marginBottom: '6px',
  },
  clauseText: {
    color: '#cbd5e1',
    lineHeight: 1.5,
  },
  
  // Loading Animation
  loadingAnimation: {
    display: 'flex',
    gap: '8px',
    alignItems: 'center',
    padding: '12px 0',
  },
  typingDot: {
    width: '10px',
    height: '10px',
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    borderRadius: '50%',
    animation: 'typing 1.5s infinite',
    animationDelay: 'calc(var(--i) * 0.2s)',
  },
  
  // Input Area Styles
  inputArea: {
    padding: '24px',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.9) 0%, rgba(22, 33, 62, 0.9) 100%)',
    borderTop: '1px solid rgba(102, 126, 234, 0.2)',
    boxShadow: '0 -8px 32px rgba(0,0,0,0.3)',
    backdropFilter: 'blur(20px)',
  },
  inputContainer: {
    maxWidth: '900px',
    margin: '0 auto',
  },
  quickActions: {
    display: 'flex',
    gap: '8px',
    marginBottom: '16px',
    flexWrap: 'wrap',
    alignItems: 'center',
  },
  quickActionsLabel: {
    fontSize: '13px',
    color: '#94a3b8',
    fontWeight: '600',
    marginRight: '8px',
  },
  quickActionButton: {
    padding: '8px 16px',
    fontSize: '12px',
    fontWeight: '500',
    border: '1px solid rgba(102, 126, 234, 0.3)',
    borderRadius: '16px',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.6) 0%, rgba(22, 33, 62, 0.6) 100%)',
    color: '#cbd5e1',
    cursor: 'pointer',
    transition: 'all 0.3s',
    boxShadow: '0 2px 8px rgba(0,0,0,0.2)',
    backdropFilter: 'blur(10px)',
  },
  functionChips: {
    display: 'flex',
    gap: '12px',
    marginBottom: '20px',
    flexWrap: 'wrap',
  },
  chip: {
    padding: '12px 20px',
    fontSize: '14px',
    fontWeight: '600',
    border: '1px solid rgba(102, 126, 234, 0.3)',
    borderRadius: '24px',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.8) 0%, rgba(22, 33, 62, 0.8) 100%)',
    color: '#cbd5e1',
    cursor: 'pointer',
    transition: 'all 0.3s',
    boxShadow: '0 4px 15px rgba(0,0,0,0.2)',
    backdropFilter: 'blur(10px)',
  },
  chipActive: {
    color: 'white',
    borderColor: 'transparent',
    boxShadow: '0 8px 25px rgba(102, 126, 234, 0.4)',
    transform: 'scale(1.05)',
  },
  inputWrapper: {
    display: 'flex',
    gap: '20px',
    alignItems: 'flex-end',
  },
  textarea: {
    flex: 1,
    padding: '24px',
    fontSize: '15px',
    border: '2px solid rgba(102, 126, 234, 0.2)',
    borderRadius: '24px',
    outline: 'none',
    resize: 'none',
    fontFamily: 'inherit',
    transition: 'all 0.3s',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.8) 0%, rgba(22, 33, 62, 0.8) 100%)',
    boxShadow: '0 8px 32px rgba(0,0,0,0.2)',
    color: '#ffffff',
    backdropFilter: 'blur(10px)',
  },
  textareaFocused: {
    borderColor: '#667eea',
    boxShadow: '0 0 0 4px rgba(102, 126, 234, 0.2), 0 12px 40px rgba(102, 126, 234, 0.3)',
  },
  sendButton: {
    width: '64px',
    height: '64px',
    borderRadius: '50%',
    border: 'none',
    background: 'linear-gradient(135deg, rgba(26, 26, 46, 0.8) 0%, rgba(22, 33, 62, 0.8) 100%)',
    color: '#94a3b8',
    fontSize: '24px',
    cursor: 'pointer',
    transition: 'all 0.3s',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    boxShadow: '0 8px 25px rgba(0,0,0,0.2)',
    backdropFilter: 'blur(10px)',
  },
  sendButtonActive: {
    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    color: 'white',
    transform: 'scale(1.1)',
    boxShadow: '0 12px 40px rgba(102, 126, 234, 0.5)',
  },
  inputFooter: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: '16px',
    fontSize: '13px',
    color: '#94a3b8',
  },
  hint: {
    fontStyle: 'italic',
  },
  vectorBadge: {
    background: 'linear-gradient(135deg, #10b981 0%, #059669 100%)',
    color: 'white',
    padding: '8px 16px',
    borderRadius: '20px',
    fontSize: '12px',
    fontWeight: '600',
    boxShadow: '0 4px 15px rgba(16, 185, 129, 0.4)',
  },
};

export default App;