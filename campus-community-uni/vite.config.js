import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import os from 'node:os'

// 启动 dev 后自动打印「手机 / 局域网访问」地址（同一 Wi-Fi 手机浏览器直接打开）
// 只展示真实网卡的 IPv4，跳过 WSL / Hyper-V / VMware 等虚拟网卡，避免把虚拟地址当手机地址
function lanInfoPlugin() {
  return {
    name: 'campus-lan-info',
    apply: 'serve',
    configureServer(server) {
      const printLanInfo = () => {
        const address = server.httpServer && server.httpServer.address()
        if (!address || typeof address === 'string') return
        const port = address.port
        const protocol = server.config.server.https ? 'https' : 'http'
        const virtualName = /vEthernet|WSL|Hyper-V|Loopback|VirtualBox|VMware|TAP|Bluetooth|Tailscale|Docker/i
        const seen = new Set()
        const candidates = []
        for (const [name, list] of Object.entries(os.networkInterfaces())) {
          if (virtualName.test(name)) continue
          for (const info of list || []) {
            if (info.family !== 'IPv4' || info.internal || /^169\.254\./.test(info.address)) continue
            if (seen.has(info.address)) continue
            seen.add(info.address)
            candidates.push({ name, address: info.address })
          }
        }
        console.log('')
        console.log('  ┌──────────────────────────────────────────────────────────────────────')
        console.log('  │ 校园圈 · 手机 / 局域网访问（手机与电脑连同一个 Wi-Fi / 热点）')
        if (!candidates.length) {
          console.log('  │ 未检测到可用的局域网 IPv4 地址：请先连接 Wi-Fi / 网线')
        } else {
          for (const c of candidates) {
            console.log(`  │ 手机浏览器打开： ${protocol}://${c.address}:${port}   （网卡：${c.name}）`)
            console.log(`  │   前端接口/图片会自动指向 ${protocol}://${c.address}:3100（后端需已在 3100 端口启动）`)
          }
        }
        console.log(`  │ 本机浏览器打开： ${protocol}://localhost:${port}`)
        console.log('  │ 手机打不开：关闭 VPN/代理、确认路由器未开 AP 隔离，并放行 Windows 防火墙 5181/3100')
        console.log('  │ 更多说明见 README「手机 / 局域网访问」；Windows 下也可双击 局域网访问.bat 查看')
        console.log('  └──────────────────────────────────────────────────────────────────────')
        console.log('')
      }
      if (server.httpServer) {
        if (server.httpServer.listening) printLanInfo()
        else server.httpServer.once('listening', printLanInfo)
      }
    }
  }
}

// 校园圈 H5 开发端口 5181（后端 Spring Boot 监听 3100）
export default defineConfig({
  plugins: [uni(), lanInfoPlugin()],
  server: {
    port: 5181,
    host: true,
    watch: {
      usePolling: true,
      interval: 300,
      ignored: ['**/.*', '**/*.zip', '**/*.docx', '**/*.mp4', '**/_shots/**']
    }
  }
})
