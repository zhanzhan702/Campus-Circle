// 极简 CDP 客户端：启动无头 Chrome、打开页面、执行 JS、点击、截图
import { spawn } from 'node:child_process'
import { mkdtempSync, writeFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import path from 'node:path'

const CHROME = 'C:\\Users\\LENOVO\\AppData\\Local\\Google\\Chrome\\Application\\chrome.exe'

export function launchChrome(port = 9333) {
  const userDataDir = mkdtempSync(path.join(tmpdir(), 'cdp-profile-'))
  const proc = spawn(
    CHROME,
    [
      '--headless=new',
      `--remote-debugging-port=${port}`,
      `--user-data-dir=${userDataDir}`,
      '--no-first-run',
      '--no-default-browser-check',
      '--disable-gpu',
      '--hide-scrollbars',
      '--disable-features=Translate',
      '--window-size=390,900',
      'about:blank'
    ],
    { stdio: 'ignore', detached: false }
  )
  return { proc, userDataDir }
}

export async function waitDevtools(port, timeout = 15000) {
  const start = Date.now()
  while (Date.now() - start < timeout) {
    try {
      const res = await fetch(`http://127.0.0.1:${port}/json/version`)
      if (res.ok) return await res.json()
    } catch (e) {
      /* 等待 Chrome 启动 */
    }
    await sleep(250)
  }
  throw new Error('Chrome devtools 端口未就绪')
}

export function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

export async function newPage(port, url) {
  const res = await fetch(`http://127.0.0.1:${port}/json/new?${encodeURIComponent(url)}`, {
    method: 'PUT'
  })
  const target = await res.json()
  const ws = new WebSocket(target.webSocketDebuggerUrl)
  await new Promise((resolve, reject) => {
    ws.addEventListener('open', resolve, { once: true })
    ws.addEventListener('error', reject, { once: true })
  })

  let nextId = 1
  const pending = new Map()
  const events = []
  const extraListeners = []

  ws.addEventListener('message', (ev) => {
    const msg = JSON.parse(ev.data)
    if (msg.id && pending.has(msg.id)) {
      const { resolve, reject } = pending.get(msg.id)
      pending.delete(msg.id)
      if (msg.error) reject(new Error(msg.error.message))
      else resolve(msg.result)
    } else if (msg.method) {
      events.push(msg)
      extraListeners.forEach((fn) => {
        try {
          fn(msg)
        } catch (err) {
          /* 忽略监听器异常 */
        }
      })
    }
  })

  function send(method, params = {}) {
    const id = nextId++
    return new Promise((resolve, reject) => {
      pending.set(id, { resolve, reject })
      ws.send(JSON.stringify({ id, method, params }))
    })
  }

  await send('Page.enable')
  await send('Runtime.enable')
  await send('Log.enable')
  await send('Network.enable')
  await send('Emulation.setDeviceMetricsOverride', {
    width: 390,
    height: 844,
    deviceScaleFactor: 2,
    mobile: true
  })
  await send('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 })
  await send('Emulation.setUserAgentOverride', {
    userAgent:
      'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1'
  })

  async function evaluate(expression, awaitPromise = false) {
    const result = await send('Runtime.evaluate', {
      expression,
      returnByValue: true,
      awaitPromise,
      userGesture: true
    })
    if (result.exceptionDetails) {
      const detail = result.exceptionDetails
      throw new Error(
        '页面 JS 异常: ' +
          (detail.exception
            ? detail.exception.description || detail.exception.value
            : detail.text)
      )
    }
    return result.result ? result.result.value : undefined
  }

  async function waitFor(expression, timeout = 20000, interval = 250) {
    const start = Date.now()
    let last
    while (Date.now() - start < timeout) {
      try {
        last = await evaluate(expression)
        if (last) return last
      } catch (e) {
        last = e.message
      }
      await sleep(interval)
    }
    throw new Error(`等待超时(${timeout}ms): ${expression}  最后结果=${JSON.stringify(last)}`)
  }

  async function screenshot(file) {
    const { data } = await send('Page.captureScreenshot', {
      format: 'png',
      captureBeyondViewport: false
    })
    writeFileSync(file, Buffer.from(data, 'base64'))
    return file
  }

  async function fullScreenshot(file) {
    const metrics = await send('Page.getLayoutMetrics')
    const height = Math.ceil(metrics.cssContentSize.height)
    const { data } = await send('Page.captureScreenshot', {
      format: 'png',
      captureBeyondViewport: true,
      clip: { x: 0, y: 0, width: 390, height, scale: 1 }
    })
    writeFileSync(file, Buffer.from(data, 'base64'))
    return file
  }

  async function click(selector) {
    // 直接调用 DOM 的 click()：headless 下比合成鼠标事件更可靠（触摸仿真会吞掉 mouse 事件）
    const done = await evaluate(`(() => {
      const el = document.querySelector(${JSON.stringify(selector)});
      if (!el) return false;
      el.click();
      return true;
    })()`)
    if (!done) throw new Error('找不到元素: ' + selector)
    await sleep(150)
  }

  async function clickAt(x, y) {
    await send('Input.dispatchMouseEvent', {
      type: 'mousePressed',
      x,
      y,
      button: 'left',
      clickCount: 1
    })
    await send('Input.dispatchMouseEvent', {
      type: 'mouseReleased',
      x,
      y,
      button: 'left',
      clickCount: 1
    })
    await sleep(150)
  }

  async function tapText(text, tag = '*') {
    const done = await evaluate(`(() => {
      const target = ${JSON.stringify(text)};
      const clean = (s) => (s || '').replace(/[\\uE000-\\uF8FF]/g, '').trim();
      const nodes = Array.from(document.querySelectorAll(${JSON.stringify(tag)}))
        .filter((n) => clean(n.textContent) === target)
        .filter((n) => { const r = n.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
      if (!nodes.length) return false;
      // 取最内层（元素最少）的那个，避免点到外层容器
      nodes.sort((a, b) => a.querySelectorAll('*').length - b.querySelectorAll('*').length);
      nodes[0].click();
      return true;
    })()`)
    if (!done) throw new Error('找不到文本节点: ' + text)
    await sleep(150)
  }

  async function typeInto(selector, text) {
    const focused = await evaluate(`(() => {
      const el = document.querySelector(${JSON.stringify(selector)});
      if (!el) return false;
      el.focus();
      return document.activeElement === el;
    })()`)
    if (!focused) throw new Error('输入框无法聚焦: ' + selector)
    await sleep(150)
    await send('Input.insertText', { text })
    await sleep(200)
  }

  function consoleMessages() {
    return events
      .filter(
        (e) =>
          e.method === 'Runtime.consoleAPICalled' ||
          e.method === 'Log.entryAdded' ||
          e.method === 'Runtime.exceptionThrown'
      )
      .map((e) => {
        if (e.method === 'Runtime.exceptionThrown') {
          const d = e.params.exceptionDetails
          return '[exception] ' + (d.exception ? d.exception.description : d.text)
        }
        if (e.method === 'Log.entryAdded') {
          return '[' + e.params.entry.level + '] ' + e.params.entry.text
        }
        const args = (e.params.args || []).map((a) => a.value ?? a.description ?? a.type)
        return '[' + e.params.type + '] ' + args.join(' ')
      })
  }

  async function goto(url, waitMs = 1500) {
    await send('Page.navigate', { url })
    await sleep(waitMs)
  }

  function close() {
    try {
      ws.close()
    } catch (e) {
      /* 忽略 */
    }
  }

  return {
    send,
    evaluate,
    waitFor,
    screenshot,
    fullScreenshot,
    click,
    tapText,
    typeInto,
    goto,
    close,
    consoleMessages,
    onEvent: (fn) => extraListeners.push(fn),
    events
  }
}

export function killChrome(proc, userDataDir) {
  try {
    proc.kill()
  } catch (e) {
    /* 忽略 */
  }
  if (userDataDir) {
    setTimeout(() => {
      try {
        rmSync(userDataDir, { recursive: true, force: true })
      } catch (e) {
        /* 忽略 */
      }
    }, 800)
  }
}
