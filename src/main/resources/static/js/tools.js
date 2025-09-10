/**
 * MCP工具交互脚本
 */
document.addEventListener('DOMContentLoaded', function() {
    // 加载工具列表
    loadTools();
    
    // 工具测试表单提交处理
    document.getElementById('tool-test-form').addEventListener('submit', function(e) {
        e.preventDefault();
        testTool();
    });
    
    // 工具选择变更时，更新参数输入框
    document.getElementById('tool-select').addEventListener('change', function() {
        updateToolParamPlaceholder(this.value);
    });
});

/**
 * 加载可用工具列表
 */
function loadTools() {
    fetch('/mcp/api/tools')
        .then(response => {
            if (!response.ok) {
                throw new Error('获取工具列表失败');
            }
            return response.json();
        })
        .then(data => {
            if (data.code === 0) {
                populateToolsTable(data.data);
                populateToolsDropdown(data.data);
            } else {
                showError('加载工具失败：' + data.message);
            }
        })
        .catch(error => {
            showError('发生错误：' + error.message);
        });
}

/**
 * 填充工具表格
 */
function populateToolsTable(tools) {
    const toolsTable = document.getElementById('tools-table').getElementsByTagName('tbody')[0];
    toolsTable.innerHTML = '';
    
    if (Object.keys(tools).length === 0) {
        const row = toolsTable.insertRow();
        const cell = row.insertCell(0);
        cell.colSpan = 3;
        cell.textContent = '没有可用的工具';
        cell.style.textAlign = 'center';
        return;
    }
    
    Object.entries(tools).forEach(([name, description]) => {
        const row = toolsTable.insertRow();
        
        const nameCell = row.insertCell(0);
        nameCell.textContent = name;
        
        const descriptionCell = row.insertCell(1);
        descriptionCell.textContent = description;
        
        const actionCell = row.insertCell(2);
        
        // 创建查看按钮
        const viewButton = document.createElement('button');
        viewButton.className = 'btn btn-sm btn-outline-info me-1';
        viewButton.innerHTML = '<i class="bi bi-info-circle"></i> 查看定义';
        viewButton.onclick = function() { viewToolSchema(name); };
        actionCell.appendChild(viewButton);
        
        // 创建测试按钮
        const testButton = document.createElement('button');
        testButton.className = 'btn btn-sm btn-outline-primary';
        testButton.innerHTML = '<i class="bi bi-play"></i> 测试工具';
        testButton.onclick = function() { 
            document.getElementById('tool-select').value = name;
            updateToolParamPlaceholder(name);
            switchToPage('tools');
            document.getElementById('tool-params').focus();
        };
        actionCell.appendChild(testButton);
    });
}

/**
 * 填充工具下拉框
 */
function populateToolsDropdown(tools) {
    const toolSelect = document.getElementById('tool-select');
    
    // 清除现有选项，保留第一个默认选项
    while (toolSelect.options.length > 1) {
        toolSelect.remove(1);
    }
    
    // 添加工具选项
    Object.entries(tools).forEach(([name, description]) => {
        const option = document.createElement('option');
        option.value = name;
        option.textContent = name + ' - ' + description;
        toolSelect.appendChild(option);
    });
}

/**
 * 查看工具Schema定义
 */
function viewToolSchema(toolName) {
    fetch(`/mcp/api/tools/schema/${toolName}`)
        .then(response => {
            if (!response.ok) {
                throw new Error('获取工具Schema失败');
            }
            return response.json();
        })
        .then(data => {
            if (data.code === 0) {
                // 显示schema定义的模态框
                const modal = new bootstrap.Modal(document.createElement('div'));
                modal.element = document.createElement('div');
                modal.element.className = 'modal fade';
                modal.element.innerHTML = `
                    <div class="modal-dialog">
                        <div class="modal-content">
                            <div class="modal-header">
                                <h5 class="modal-title">${toolName} 参数定义</h5>
                                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                            </div>
                            <div class="modal-body">
                                <pre class="bg-light p-3"><code>${JSON.stringify(JSON.parse(data.data), null, 2)}</code></pre>
                            </div>
                        </div>
                    </div>
                `;
                document.body.appendChild(modal.element);
                const bsModal = new bootstrap.Modal(modal.element);
                bsModal.show();
                
                // 模态框关闭时删除元素
                modal.element.addEventListener('hidden.bs.modal', function() {
                    document.body.removeChild(modal.element);
                });
            } else {
                showError('获取工具定义失败：' + data.message);
            }
        })
        .catch(error => {
            showError('发生错误：' + error.message);
        });
}

/**
 * 更新工具参数占位符
 */
function updateToolParamPlaceholder(toolName) {
    if (!toolName || toolName === '请选择工具...') {
        document.getElementById('tool-params').placeholder = '{"param1": "value1", "param2": "value2"}';
        return;
    }
    
    fetch(`/mcp/api/tools/schema/${toolName}`)
        .then(response => {
            if (!response.ok) {
                throw new Error('获取工具Schema失败');
            }
            return response.json();
        })
        .then(data => {
            if (data.code === 0) {
                try {
                    const schema = JSON.parse(data.data);
                    let example = {};
                    
                    // 从schema中提取示例值
                    if (schema.properties) {
                        Object.entries(schema.properties).forEach(([key, prop]) => {
                            if (prop.type === 'string') {
                                example[key] = prop.description ? `"示例：${prop.description}"` : '""';
                            } else if (prop.type === 'number' || prop.type === 'integer') {
                                example[key] = 0;
                            } else if (prop.type === 'boolean') {
                                example[key] = false;
                            } else if (prop.type === 'object') {
                                example[key] = {};
                            } else if (prop.type === 'array') {
                                example[key] = [];
                            }
                        });
                    }
                    
                    // 更新占位符
                    document.getElementById('tool-params').placeholder = JSON.stringify(example, null, 2);
                } catch (e) {
                    console.error('解析Schema失败', e);
                }
            }
        })
        .catch(error => {
            console.error('获取Schema失败', error);
        });
}

/**
 * 测试工具
 */
function testTool() {
    const toolName = document.getElementById('tool-select').value;
    if (!toolName || toolName === '请选择工具...') {
        showError('请先选择一个工具');
        return;
    }
    
    const paramsText = document.getElementById('tool-params').value.trim();
    let params;
    
    try {
        params = paramsText ? JSON.parse(paramsText) : {};
    } catch (e) {
        showError('JSON格式错误，请检查参数格式');
        return;
    }
    
    // 显示加载状态
    const resultArea = document.getElementById('tool-result');
    resultArea.textContent = '执行中...';
    resultArea.classList.add('text-secondary');
    
    // 发送请求
    fetch('/mcp/api/tools/execute', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify({
            toolName: toolName,
            parameters: params
        })
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('工具执行失败');
        }
        return response.json();
    })
    .then(data => {
        resultArea.classList.remove('text-secondary');
        
        if (data.code === 0) {
            resultArea.textContent = JSON.stringify(data.data, null, 2);
        } else {
            resultArea.textContent = '执行失败：' + data.message;
            resultArea.classList.add('text-danger');
        }
    })
    .catch(error => {
        resultArea.classList.remove('text-secondary');
        resultArea.classList.add('text-danger');
        resultArea.textContent = '发生错误：' + error.message;
    });
}

