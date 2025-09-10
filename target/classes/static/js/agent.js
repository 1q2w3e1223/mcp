/**
 * MCP Agent交互脚本
 */
let conversationId = '';
let eventSource = null;

document.addEventListener('DOMContentLoaded', function() {
    // 发送按钮点击事件
    document.getElementById('send-button').addEventListener('click', sendMessage);
    
    // 输入框按键事件（按Enter发送，按Shift+Enter换行）
    document.getElementById('user-input').addEventListener('keydown', function(e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendMessage();
        }
    });

    // 显示执行计划的模态框初始化
    const executionPlanModal = new bootstrap.Modal(document.getElementById('execution-plan-modal'));
    
    // 在聊天界面中点击执行计划链接时
    document.addEventListener('click', function(e) {
        if (e.target && e.target.classList.contains('plan-link')) {
            e.preventDefault();
            const planData = JSON.parse(decodeURIComponent(e.target.dataset.plan));
            showExecutionPlan(planData, executionPlanModal);
        }
    });
});

/**
 * 发送消息给Agent
 */
function sendMessage() {
    const userInput = document.getElementById('user-input');
    const message = userInput.value.trim();
    
    if (!message) {
        return; // 不发送空消息
    }
    
    // 显示用户消息
    appendMessage('user', message);
    userInput.value = '';
    
    // 检查流式模式开关是否打开
    const isStreamMode = document.getElementById('stream-switch').checked;
    
    if (isStreamMode) {
        sendStreamRequest(message);
    } else {
        sendNormalRequest(message);
    }
}

/**
 * 发送普通请求
 */
function sendNormalRequest(message) {
    // 显示加载指示器
    appendLoadingIndicator();
    
    fetch('/mcp/api/agent/send', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify({
            userMessage: message,
            conversationId: conversationId
        })
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('网络错误，请稍后重试');
        }
        return response.json();
    })
    .then(data => {
        // 移除加载指示器
        removeLoadingIndicator();
        
        if (data.code === 0) {
            // 更新会话ID
            conversationId = data.data.sessionId;
            
            // 显示Agent响应
            appendMessage('agent', data.data.content);
            
            // 如果有执行计划，可以添加查看计划的链接
            if (data.data.toolResults && data.data.toolResults.plan) {
                appendPlanLink(data.data.toolResults.plan);
            }
        } else {
            showError('请求失败：' + data.message);
        }
    })
    .catch(error => {
        removeLoadingIndicator();
        showError('发生错误：' + error.message);
    });
}

/**
 * 发送流式请求
 */
function sendStreamRequest(message) {
    // 如果已经存在事件源，先关闭
    if (eventSource) {
        eventSource.close();
    }
    
    // 显示加载指示器
    appendLoadingIndicator();
    
    // 准备请求参数
    const requestData = {
        userMessage: message,
        conversationId: conversationId
    };
    
    // 使用fetch先发送POST请求，然后创建SSE连接
    fetch('/mcp/api/agent/stream', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(requestData)
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('网络错误，请稍后重试');
        }
        
        // 移除加载指示器
        removeLoadingIndicator();
        
        // 创建Agent响应容器
        const messageContainer = document.createElement('div');
        messageContainer.className = 'message-container';
        
        const agentMessage = document.createElement('div');
        agentMessage.className = 'agent-message';
        agentMessage.id = 'stream-message-' + Date.now();
        
        messageContainer.appendChild(agentMessage);
        document.getElementById('chat-messages').appendChild(messageContainer);
        
        // 创建EventSource来接收流式响应
        const url = new URL('/mcp/api/agent/stream', window.location.origin);
        eventSource = new EventSource(url);
        
        let fullContent = '';
        
        eventSource.onmessage = function(event) {
            const data = JSON.parse(event.data);
            
            // 更新会话ID
            if (data.sessionId) {
                conversationId = data.sessionId;
            }
            
            // 添加内容到消息
            fullContent += data.content;
            agentMessage.innerHTML = marked.parse(fullContent);
            
            // 滚动到底部
            scrollToBottom();
            
            // 如果完成，关闭事件源
            if (data.done) {
                eventSource.close();
                eventSource = null;
            }
        };
        
        eventSource.onerror = function() {
            eventSource.close();
            eventSource = null;
            showError('流式响应出错，已关闭连接');
        };
    })
    .catch(error => {
        removeLoadingIndicator();
        showError('发生错误：' + error.message);
    });
}

/**
 * 添加消息到聊天区域
 */
function appendMessage(sender, content) {
    const messagesContainer = document.getElementById('chat-messages');
    
    const messageContainer = document.createElement('div');
    messageContainer.className = 'message-container';
    
    const messageDiv = document.createElement('div');
    messageDiv.className = sender + '-message';
    
    if (sender === 'user') {
        // 用户消息不需要解析Markdown
        messageDiv.textContent = content;
    } else {
        // Agent消息需要解析Markdown
        messageDiv.innerHTML = marked.parse(content);
    }
    
    messageContainer.appendChild(messageDiv);
    messagesContainer.appendChild(messageContainer);
    
    // 滚动到底部
    scrollToBottom();
}

/**
 * 添加执行计划链接
 */
function appendPlanLink(plan) {
    const messagesContainer = document.getElementById('chat-messages');
    
    const linkContainer = document.createElement('div');
    linkContainer.className = 'system-message';
    
    const planLink = document.createElement('a');
    planLink.href = '#';
    planLink.className = 'plan-link';
    planLink.textContent = '查看执行计划';
    planLink.dataset.plan = encodeURIComponent(JSON.stringify(plan));
    
    linkContainer.appendChild(planLink);
    messagesContainer.appendChild(linkContainer);
    
    // 滚动到底部
    scrollToBottom();
}

/**
 * 显示执行计划详情
 */
function showExecutionPlan(plan, modal) {
    // 填充计划概要
    document.getElementById('plan-summary').textContent = plan.summary || '无执行计划概要';
    
    // 填充步骤表格
    const stepsTable = document.getElementById('plan-steps-table').getElementsByTagName('tbody')[0];
    stepsTable.innerHTML = '';
    
    if (plan.steps && plan.steps.length > 0) {
        plan.steps.forEach(step => {
            const row = stepsTable.insertRow();
            
            const idCell = row.insertCell(0);
            idCell.textContent = step.stepId;
            
            const descCell = row.insertCell(1);
            descCell.textContent = step.description;
            
            const toolCell = row.insertCell(2);
            toolCell.textContent = step.tool || '无工具';
            
            const statusCell = row.insertCell(3);
            // 根据状态设置不同颜色
            switch (step.status) {
                case 'completed':
                    statusCell.innerHTML = '<span class="badge bg-success">已完成</span>';
                    break;
                case 'in_progress':
                    statusCell.innerHTML = '<span class="badge bg-primary">进行中</span>';
                    break;
                case 'failed':
                    statusCell.innerHTML = '<span class="badge bg-danger">失败</span>';
                    break;
                case 'pending':
                    statusCell.innerHTML = '<span class="badge bg-secondary">等待中</span>';
                    break;
                default:
                    statusCell.textContent = step.status;
            }
            
            const resultCell = row.insertCell(4);
            resultCell.textContent = step.result || '无结果';
        });
    } else {
        const row = stepsTable.insertRow();
        const cell = row.insertCell(0);
        cell.colSpan = 5;
        cell.textContent = '无执行步骤';
        cell.style.textAlign = 'center';
    }
    
    // 显示模态框
    modal.show();
}

/**
 * 添加加载指示器
 */
function appendLoadingIndicator() {
    const messagesContainer = document.getElementById('chat-messages');
    
    const loadingDiv = document.createElement('div');
    loadingDiv.className = 'loading-container system-message';
    loadingDiv.id = 'loading-indicator';
    
    const loadingAnimation = document.createElement('div');
    loadingAnimation.className = 'loading';
    loadingAnimation.innerHTML = '<div></div><div></div><div></div><div></div>';
    
    loadingDiv.appendChild(loadingAnimation);
    messagesContainer.appendChild(loadingDiv);
    
    // 滚动到底部
    scrollToBottom();
}

/**
 * 移除加载指示器
 */
function removeLoadingIndicator() {
    const loadingIndicator = document.getElementById('loading-indicator');
    if (loadingIndicator) {
        loadingIndicator.remove();
    }
}

/**
 * 滚动到对话底部
 */
function scrollToBottom() {
    const messagesContainer = document.getElementById('chat-messages');
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

