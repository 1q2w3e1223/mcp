/**
 * MCP前端主脚本
 */
document.addEventListener('DOMContentLoaded', function() {
    // 初始化标记渲染器和代码高亮
    marked.setOptions({
        highlight: function(code, lang) {
            if (lang && hljs.getLanguage(lang)) {
                return hljs.highlight(code, { language: lang }).value;
            }
            return hljs.highlightAuto(code).value;
        },
        breaks: true
    });

    // 侧边栏导航切换
    const navLinks = document.querySelectorAll('.sidebar .nav-link');
    const contentPages = document.querySelectorAll('.content-page');
    
    navLinks.forEach(link => {
        link.addEventListener('click', function(e) {
            e.preventDefault();
            
            // 更新激活的导航项
            navLinks.forEach(item => item.classList.remove('active'));
            this.classList.add('active');
            
            // 显示对应的内容页面
            const targetId = this.id.replace('-tab', '-page');
            contentPages.forEach(page => {
                page.style.display = 'none';
                if (page.id === targetId) {
                    page.style.display = 'block';
                }
            });
        });
    });

    // 新建会话按钮
    document.getElementById('new-chat-btn').addEventListener('click', function() {
        if (confirm('确定要开始新的会话吗？当前会话将被清除。')) {
            // 清除聊天记录并初始化新会话
            document.getElementById('chat-messages').innerHTML = '<div class="system-message">新的会话已开始。您可以在下方输入框中向Agent提问。</div>';
            conversationId = ''; // 清除会话ID
            
            // 将焦点移动到输入框
            document.getElementById('user-input').focus();
        }
    });

    // 设置表单处理
    document.getElementById('settings-form').addEventListener('submit', function(e) {
        e.preventDefault();
        
        const settings = {
            llmApiUrl: document.getElementById('llm-api-url').value,
            llmApiToken: document.getElementById('llm-api-token').value,
            timeout: document.getElementById('timeout-setting').value
        };
        
        // 保存设置到本地存储
        localStorage.setItem('mcpSettings', JSON.stringify(settings));
        
        alert('设置已保存');
    });

    // 从本地存储加载设置
    function loadSettings() {
        const settingsStr = localStorage.getItem('mcpSettings');
        if (settingsStr) {
            const settings = JSON.parse(settingsStr);
            document.getElementById('llm-api-url').value = settings.llmApiUrl || '';
            document.getElementById('llm-api-token').value = settings.llmApiToken || '';
            document.getElementById('timeout-setting').value = settings.timeout || 120000;
        }
    }
    
    // 在页面加载时执行初始化
    loadSettings();
    initializeSwitchListeners();
});

// 页面切换逻辑辅助函数
function switchToPage(pageId) {
    const navLinks = document.querySelectorAll('.sidebar .nav-link');
    const contentPages = document.querySelectorAll('.content-page');
    
    // 更新激活的导航项
    navLinks.forEach(item => item.classList.remove('active'));
    document.getElementById(pageId + '-tab').classList.add('active');
    
    // 显示对应的内容页面
    contentPages.forEach(page => {
        page.style.display = 'none';
        if (page.id === pageId + '-page') {
            page.style.display = 'block';
        }
    });
}

// 初始化开关事件监听器
function initializeSwitchListeners() {
    const streamSwitch = document.getElementById('stream-switch');
    streamSwitch.addEventListener('change', function() {
        localStorage.setItem('streamMode', this.checked);
    });
    
    // 从本地存储加载开关状态
    const streamMode = localStorage.getItem('streamMode');
    if (streamMode !== null) {
        streamSwitch.checked = (streamMode === 'true');
    }
}

// 辅助函数：格式化日期时间
function formatDateTime(date) {
    const options = {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hour12: false
    };
    return new Date(date).toLocaleString('zh-CN', options);
}

// 显示错误消息
function showError(message) {
    const errorDiv = document.createElement('div');
    errorDiv.className = 'alert alert-danger mt-3';
    errorDiv.textContent = message;
    
    const main = document.querySelector('main');
    main.insertBefore(errorDiv, main.firstChild);
    
    // 5秒后自动消失
    setTimeout(() => {
        errorDiv.style.opacity = '0';
        setTimeout(() => {
            errorDiv.remove();
        }, 500);
    }, 5000);
}

