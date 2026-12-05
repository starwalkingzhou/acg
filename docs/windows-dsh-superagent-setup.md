# Windows 10 下安装与启动 dsh-superagent

本文记录在 Windows 10 上安装并启动 [dsh-superagent-prototype](https://github.com/deepseek-ai/dsh-superagent-prototype) 的推荐步骤，以及过程中遇到的 Unix 假设问题与规避办法。背景见 [Issue #1](https://github.com/starwalkingzhou/acg/issues/1)。

## 0. 推荐方式一览

| 项 | 值 |
| --- | --- |
| OS | Windows 10 |
| Node | 22.x（原型要求 22.19+ 或 24+） |
| DSH CLI | `@deepseek-ai/dsh@0.2.1-rc.3` |
| profile | `superagent`（与 Desktop、日常 profile 分开） |
| 面板 | <http://127.0.0.1:3082>，侧栏 **Superagent** |
| 启动 | `dsh --profile superagent --no-open` |
| 停止 | 前台 `Ctrl+C`；后台用 `Stop-Process` |
| 启停脚本 | 不使用官方 `scripts/dsh-superagent`（依赖 `tmux` / `fcntl`） |

## 1. 前置检查

在 PowerShell 中逐条确认：

```powershell
node -v
pnpm -v
git --version
where.exe dsh
dsh --version
gh-agent api user --jq .login
```

`gh-agent` 包装脚本的创建与 Token 登录见 [4.2](#42-gh-agent-浏览器登录失败)。

注意 `dsh` 的来源：`where.exe dsh` 应指向全局安装的 CLI。`%USERPROFILE%\.dsh\profiles\node_modules` 下可能还有 Desktop 带来的旧版（如 `0.1.0-rc.7`），它不满足原型 `^0.2.1` 的要求，不要把它当全局 `dsh` 使用。

## 2. 安装

### 2.1 安装 DSH CLI

```powershell
npm install -g @deepseek-ai/dsh@0.2.1-rc.3
where.exe dsh
dsh --version
```

装完重开终端，确保 `dsh --version` 输出 `0.2.1-rc.3`。

### 2.2 准备原型（需要 Windows 适配）

```powershell
git clone https://github.com/deepseek-ai/dsh-superagent-prototype.git D:\src\dsh-superagent-prototype
cd D:\src\dsh-superagent-prototype
pnpm install
pnpm build
```

原版原型按 Unix 设计，Windows 上直接运行会在路径、`env`、`bash`、`sh` 等位置失败；需要使用带 Windows 适配的构建，具体差异见 [4.3](#43-原型里的-unix-假设)。

### 2.3 创建 `superagent` profile（仅首次）

在原型目录中执行：

```powershell
dsh superagent --from-default-profile web --dump-config > $null
dsh plugin --profile superagent add "link:$((Get-Location).Path)"
```

第一条命令从 DSH Web 模板生成 `%USERPROFILE%\.dsh\profiles\superagent`；第二条把当前原型目录链接进该 profile。

**只对新安装执行第一条命令。** profile 已存在时，它会替换整个 profile 并删除其中的 `cordis.patch.yml`，升级时不要使用。

### 2.4 机器配置

编辑 `%USERPROFILE%\.dsh\profiles\superagent\cordis.patch.yml`，至少写入面板端口和状态目录：

```yaml
- id: webserver
  config:
    host: 127.0.0.1
    port: 3082
- id: dsh-superagent
  config:
    stateDir: C:/Users/<你的用户名>/.dsh/state/superagent
```

- `stateDir` 必须是绝对路径且目录可写；Windows 路径建议用正斜杠 `C:/...`，避免反斜杠在 YAML 中转义。
- `stateDir` 保存数据库、锁、worker shim、Agent 的 git 配置和 Ticket 目录，升级前请先备份。

## 3. 启动与停止

```powershell
dsh --profile superagent --no-open
```

前台运行，日志直接打印。需要让服务常驻时，另开一个 PowerShell 窗口执行启动命令；关闭该窗口会结束服务。首次启动后打开 <http://127.0.0.1:3082>，点侧栏 **Superagent**，按概览提示配置 Source、Policy 与 Execution。

停止：

- 前台运行时按 `Ctrl+C`。
- 后台启动时，按命令行找到进程再结束：

```powershell
Get-CimInstance Win32_Process |
  Where-Object { $_.Name -eq 'node.exe' -and $_.CommandLine -match 'bin\.js.*--profile superagent' } |
  ForEach-Object { Stop-Process -Id $_.ProcessId }
```

`Stop-Process` 会直接结束进程；有 Ticket 正在执行时，先等它结束，或先在面板里暂停处理。

改完 profile 配置或插件后，停止再启动即可。官方 `scripts/dsh-superagent start/stop` 依赖 Python 的 `fcntl` 和 `tmux`，Windows 原生环境没有这些，因此直接使用上面的命令。

## 4. 踩坑与规避

### 4.1 命令行 `dsh` 与 Desktop 混淆

- 现象：PATH 上起初没有可用的全局 `dsh`；`%USERPROFILE%\.dsh\profiles\node_modules` 里还有旧版 CLI（`0.1.0-rc.7`）。
- 处理：用 `where.exe dsh` 和 `dsh --version` 确认全局 CLI；必要时执行 `npm install -g @deepseek-ai/dsh@0.2.1-rc.3` 后重开终端。Desktop 的 profile 和依赖是另一条链路，不要把 `profiles/node_modules` 里的旧版当成全局命令。

### 4.2 `gh-agent` 浏览器登录失败

- 现象：`gh-agent auth login` 走浏览器 OAuth 时，回连 GitHub 换 token 超时。
- 处理：改用 Personal Access Token（Classic）。至少包含 `repo`、`read:org`、`workflow`、`notifications` 权限；本机实际 token 还带 `user`。

Windows 包装脚本 `%USERPROFILE%\.local\bin\gh-agent.cmd`：

```bat
@echo off
set "GH_CONFIG_DIR=%USERPROFILE%\.config\gh-agent"
gh %*
```

确保 `%USERPROFILE%\.local\bin` 在 `PATH` 上，然后登录并核验：

```powershell
Get-Content $env:USERPROFILE\token.txt | gh-agent auth login --with-token
gh-agent auth status
gh-agent api user --jq .login
Remove-Item $env:USERPROFILE\token.txt
```

应显示 `zhouzhigang0023-byte` 以及上面列出的 scopes。面板里 GitHub Source 的 CLI 可以填 `C:/Program Files/GitHub CLI/gh.exe`；本机使用的适配构建会给 worker 注入 `GH_CONFIG_DIR=%USERPROFILE%\.config\gh-agent`，所以 worker 的 `gh` 也使用 Agent 账号。

### 4.3 原型里的 Unix 假设

| 原版假设 | Windows 现象 | 规避 |
| --- | --- | --- |
| `stateDir` 只接受以 `/` 开头的路径 | `C:/...` 被配置校验拒绝，启动失败 | 使用支持 Windows 绝对路径的构建；配置写 `C:/Users/...` |
| 启动探测使用 Unix 的 `env` 命令 | `spawn env ENOENT` | 改为通过子进程环境变量传 `PATH`，不依赖 `env.exe` |
| 主 Session 工具限制写死 `bash` | `tools.restrict() names unknown global tool "bash"` | 只限制当前 profile 实际存在的工具，同时允许 `pwsh` |
| worker shim / prepare 使用 `/bin/sh` | shim 无法执行，prepare 失败 | Windows 下写 `.cmd` shim；prepare 用 Git for Windows 的 `sh.exe`（`C:\Program Files\Git\bin\sh.exe`，可用 `DSH_SUPERAGENT_SHELL` 覆盖） |
| `scripts/dsh-superagent` 依赖 `tmux`、`fcntl` | 脚本无法在 Windows 原生 Python 下运行 | 不用脚本，改用 `dsh --profile superagent --no-open` 启动 |

这些适配目前在本机原型的本地检出中，主要涉及 `src/deployment.ts`、`src/infra/environment.ts`、`src/app/sessions.ts`、`src/executor/dsh.ts` 和 `src/infra/commands.ts`；截至本文记录时尚未提交到原型上游。换机器复现时要带上这些改动，或等待上游支持；只用原版无法在 Windows 上直接跑通。

### 4.4 Desktop 的「预览版说明」弹窗

- 现象：DeepSeek Harness Desktop 弹出预览版说明，随后提示「暂时无法保存确认状态，请重试」。
- 处理：它与 CLI 和 `superagent` profile 不是同一条链路，不影响启动和面板使用；关掉弹窗继续即可。

## 5. 冒烟验证：在本仓库 Issue 里派活

先在面板里确认：

1. **GitHub Source**：仓库 `starwalkingzhou/acg`，CLI 指向已登录 `zhouzhigang0023-byte` 的 `gh`。
2. **Policy**：允许名单里有 `starwalkingzhou`（冒烟操作者的账号）。
3. **Eval**：`observe`，只记录主动候选；明确 @ 的请求不受此限制。
4. **Execution**：Ticket 目录根与 prepare 命令。Windows 下 prepare 由 Git Bash 的 `sh.exe` 执行，可以用 POSIX 写法，例如：

```sh
git -C "D:/code/acg" fetch --no-tags "https://github.com/$DSH_SUPERAGENT_GITHUB_REPOSITORY.git" "${DSH_SUPERAGENT_GITHUB_PR_HEAD:-HEAD}:refs/dsh-superagent/$DSH_SUPERAGENT_TICKET" &&
git -C "D:/code/acg" worktree add -b "agent/$DSH_SUPERAGENT_NAME" "$DSH_SUPERAGENT_DIR" "refs/dsh-superagent/$DSH_SUPERAGENT_TICKET"
```

把 `D:/code/acg` 换成你本机的 acg 克隆路径；该克隆要能被 Agent 账号 `fetch`。

然后在本仓库的 Issue 里发一条评论（必须使用允许名单上的账号，且要发**新评论**；编辑已有 Issue 正文补 @ 不会触发）：

```text
@zhouzhigang0023-byte 请新建 docs/smoke-test.md，内容只有一行“dsh-superagent 冒烟通过”，然后开 PR，不要自动合并。
```

大约一个轮询间隔（默认 60 秒）后，面板的概览（Overview）会出现 Ticket。worker 会在 `agent/<ticket 名>` 分支上工作，并以 `zhouzhigang0023-byte` 身份开 PR。确认：

- Ticket 出现在概览，状态从排队到运行再到完成；
- PR 作者是 `zhouzhigang0023-byte`，分支名以 `agent/` 开头；
- PR 内容是预期的单行文件，没有被自动合并。

验证完可以关掉这个冒烟 PR 和 Issue 评论，避免留下噪音。

## 6. 排错速查

| 症状 | 先检查 |
| --- | --- |
| 面板打不开 | 进程是否在跑（命令行含 `--profile superagent`）；`Get-NetTCPConnection -LocalPort 3082` |
| `The agent GitHub CLI cannot read its account` | `gh-agent auth status`；`GH_CONFIG_DIR` 是否指向 `%USERPROFILE%\.config\gh-agent` |
| `spawn env ENOENT` | 原型还是 Unix 版，换 Windows 适配构建 |
| `tools.restrict() names unknown global tool "bash"` | 同上，主 Session 工具限制还没适配 `pwsh` |
| `The prepare command failed: ...` | 在 Git Bash 里手动执行 prepare；检查 `D:/.../acg` 克隆路径和 Agent 的 fetch 权限 |
| @ 了 Agent 但没反应 | Source 是否启用、账号是否在允许名单、处理是否暂停；是否使用了新评论而不是编辑正文 |
| 日志提示插件与 dsh 不兼容 | `dsh --version` 是否满足原型的 `engines.dsh`（当前 `^0.2.1-alpha.2`） |

## 参考

- 原型安装说明：<https://github.com/deepseek-ai/dsh-superagent-prototype/blob/main/SETUP.md>
- 部署、启动与排错：<https://github.com/deepseek-ai/dsh-superagent-prototype/blob/main/docs/006-deployment.md>
- 背景与讨论：[Issue #1](https://github.com/starwalkingzhou/acg/issues/1)
