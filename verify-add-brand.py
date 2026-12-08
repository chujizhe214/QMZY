# -*- coding: utf-8 -*-
"""走查「添加品牌工作台」：登录 -> 工作台页 -> 打开弹窗 -> 填表提交 -> 卡片出现"""
import os
from playwright.sync_api import sync_playwright

BASE = 'http://127.0.0.1:8080'
SHOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'shots')
os.makedirs(SHOT, exist_ok=True)
errors = []

with sync_playwright() as p:
    browser = p.chromium.launch(channel='chrome', headless=True)
    page = browser.new_page(viewport={'width': 1440, 'height': 940})
    page.on('console', lambda m: errors.append(m.text) if m.type == 'error' else None)
    page.on('pageerror', lambda e: errors.append(str(e)))

    page.goto(BASE, wait_until='networkidle')
    page.fill('#login-username', 'operator')
    page.fill('#login-password', 'GeoOperator2026!')
    page.click('#login-form button[type=submit]')
    page.wait_for_selector('#app:not([hidden])', timeout=20000)
    page.wait_for_timeout(1200)

    page.click('[data-route="workspaces"]')
    page.wait_for_timeout(1500)
    page.screenshot(path=os.path.join(SHOT, '20-workspaces.png'))
    body = page.inner_text('body')
    print('工作台页出现「星野科技」:', '星野科技' in body)
    print('工作台页出现硬编码分数 72.4:', '72.4' in body)
    print('出现「仅演示样本」标记:', '仅演示样本' in body)
    print('出现「待采集」标记:', '待采集' in body)

    page.click('[data-action="add-workspace"]')
    page.wait_for_selector('#new-brand-name', timeout=8000)
    page.wait_for_timeout(400)
    page.screenshot(path=os.path.join(SHOT, '21-add-workspace-form.png'))
    print('弹窗里有品牌名输入框:', page.is_visible('#new-brand-name'))
    print('弹窗里有问题输入框:', page.is_visible('#new-brand-questions'))

    page.fill('#new-brand-name', '走查临时品牌')
    page.fill('#new-brand-industry', '功效护肤')
    page.fill('#new-brand-aliases', '走查品,临时别名')
    page.fill('#new-brand-questions', '走查问题一？\n走查问题二？')
    page.click('[data-action="create-brand"]')
    page.wait_for_timeout(2500)
    page.screenshot(path=os.path.join(SHOT, '22-workspaces-after-create.png'))
    body2 = page.inner_text('body')
    print('新品牌卡片出现:', '走查临时品牌' in body2)
    print('新品牌状态为待采集:', '待采集' in body2)
    print('toast 提示已创建:', '已创建' in body2)
    print('sidebrand 已切换:', page.inner_text('#sidebar-brand'))
    print('控制台错误数:', len([e for e in errors if 'Failed to load resource' not in e]))

    browser.close()
