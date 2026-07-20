# -*- coding: utf-8 -*-
import json
import re
from pathlib import Path

p = Path(r'C:\Users\21223\.cursor\projects\e-code-Somirk-Admin\agent-transcripts\3e7f1e80-5e4d-4054-8e7b-74571eb6f83e\subagents\6a9af62d-ea6d-4351-b0a2-88c19840fe2f.jsonl')
line = p.read_text(encoding='utf-8').splitlines()[15]
obj = json.loads(line)
content = None
for item in obj['message']['content']:
    if item.get('type') == 'tool_use' and item.get('name') == 'Write':
        if 'SettingsView.vue' in item['input'].get('path', ''):
            content = item['input']['contents']
            break

out_path = Path(r'E:\code\Somirk-Admin\_settingsview_clean.vue')
out_path.write_text(content, encoding='utf-8')

out = []
out.append(f'CLEAN FILE: {out_path} ({len(content)} chars)')
out.append('SOURCE: 3e7f1e80/subagents/6a9af62d L16 Write tool')
out.append('')

out.append('=== PAGE SHELL / ACTIONS ===')
for s in ['系统配置', '保存配置', '刷新缓存', '站点、登录注册、存储、短信、邮件、支付与安全策略统一配置。']:
    out.append(f'  {s}: {"YES" if s in content else "NO"}')

out.append('')
out.append('=== EMBEDDED TABS ===')
for m in re.finditer(r'NTabPane name="([^"]+)" tab="([^"]+)"', content):
    out.append(f'  {m.group(1)} -> {m.group(2)}')

out.append('')
out.append('=== OPTION ARRAYS ===')
for name in [
    'captchaTypeOptions', 'watermarkTypeOptions', 'smsProviderOptions',
    'storageProviderOptions', 'alipayGatewayOptions', 'tokenStyleOptions'
]:
    m = re.search(rf'const {name} = \[([\s\S]*?)\n\]', content)
    if m:
        out.append(f'{name}:')
        for lab, val in re.findall(r"label: '([^']+)', value: '([^']+)'", m.group(1)):
            out.append(f'  {val} -> {lab}')

out.append('')
out.append('=== COLLAPSE SECTIONS ===')
for t in re.findall(r'NCollapseItem title="([^"]+)"', content):
    out.append(f'  - {t}')

out.append('')
out.append('=== PUSH SUB-TABS ===')
for t in re.findall(r'NTabPane name="[^"]+" tab="([^"]+)"', content):
    if t in ('钉钉', '飞书', '企业微信'):
        out.append(f'  - {t}')

out.append('')
out.append('=== FORM LABELS BY groupCode ===')
parts = re.split(
    r"<template v-(?:else-if|if)=\"group\.groupCode === '([^']+)'\">",
    content
)
for i in range(1, len(parts), 2):
    code = parts[i]
    block = parts[i + 1] if i + 1 < len(parts) else ''
    labels = re.findall(r'NFormItem[^>]*label="([^"]+)"', block)
    if labels:
        out.append(f'[{code}]')
        for l in labels:
            out.append(f'  - {l}')

out.append('')
out.append('=== SMS TABLE / MODAL STRINGS ===')
for s in ['基础配置', '模板配置', '测试发送', '发送记录', '查看全部', '短信发送记录', '手机号', '验证码', '状态', '发送时间', '成功', '失败', '发送中', '暂无发送记录']:
    if s in content:
        out.append(f'  - {s}')

out.append('')
out.append('=== MESSAGE STRINGS ===')
msgs = re.findall(r"message\.(?:success|warning|error)\('([^']+)'\)", content)
for m in msgs:
    out.append(f'  - {m}')

mapping_path = Path(r'E:\code\Somirk-Admin\_label_mapping.txt')
mapping_path.write_text('\n'.join(out), encoding='utf-8')
print('done', len(out), 'lines')
