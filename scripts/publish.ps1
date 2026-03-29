#!/usr/bin/env pwsh
# ============================================================
# FlashMall - GitHub 发布脚本
# 使用方法: .\publish.ps1 -Token "ghp_xxx"
# ============================================================

param(
    [Parameter(Mandatory = $false)]
    [string]$Token,
    
    [Parameter(Mandatory = $false)]
    [string]$RepoName = "flashmall"
)

$ErrorActionPreference = "Stop"
$WorkDir = Split-Path $PSCommandPath -Parent

# 彩色输出函数
function Write-Step { param($msg) Write-Host "📦 $msg" -ForegroundColor Cyan }
function Write-Success { param($msg) Write-Host "✅ $msg" -ForegroundColor Green }
function Write-Warn { param($msg) Write-Host "⚠️  $msg" -ForegroundColor Yellow }
function Write-ErrorExit { param($msg) Write-Host "❌ $msg" -ForegroundColor Red; exit 1 }

# Token 检查
if ([string]::IsNullOrWhiteSpace($Token)) {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Yellow
    Write-Host "  GitHub Token 未提供！" -ForegroundColor Red
    Write-Host "========================================" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "请重新运行脚本并提供 Token："
    Write-Host "  .\publish.ps1 -Token 'ghp_你的Token'"
    Write-Host ""
    Write-Host "Token 生成地址：https://github.com/settings/tokens"
    Write-Host "需要勾选：repo (Full control of private repositories)"
    Write-Host ""
    exit 1
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  FlashMall 发布到 GitHub" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 检查 Git
Write-Step "检查 Git..."
$gitVersion = git --version 2>$null
if (-not $gitVersion) {
    Write-ErrorExit "未安装 Git，请先安装 Git"
}
Write-Success "Git 已安装: $gitVersion"

# 检查 GitHub CLI
Write-Step "检查 gh CLI..."
$ghVersion = gh --version 2>$null
if (-not $ghVersion) {
    Write-Warn "未安装 GitHub CLI，将使用 curl 方式发布"
    $UseCurl = $true
} else {
    $UseCurl = $false
}
Write-Success "准备就绪"

# 配置 Git
Write-Step "配置 Git 用户信息..."
git config --global user.email "bot@flashmall.com" 2>$null
git config --global user.name "FlashMall Bot" 2>$null
git config --global init.defaultBranch main 2>$null
Write-Success "Git 配置完成"

# 进入工作目录
Set-Location $WorkDir

# 检查是否已有 .git
Write-Step "检查 Git 仓库..."
if (Test-Path ".git") {
    Write-Warn "已有 .git 仓库，将强制推送"
    $IsNewRepo = $false
} else {
    Write-Step "初始化 Git 仓库..."
    git init
    $IsNewRepo = $true
}
Write-Success "仓库状态确认"

# 创建 .gitignore (如果不存在)
if (-not (Test-Path ".gitignore")) {
    Write-Step "创建 .gitignore..."
    @"
target/
*.class
*.jar
.idea/
*.iml
.DS_Store
.env
*.log
logs/
.mvn/
"@ | Out-File -FilePath ".gitignore" -Encoding UTF8
    Write-Success ".gitignore 创建完成"
}

# 添加所有文件
Write-Step "添加文件到 Git..."
git add .
Write-Success "文件已添加到暂存区"

# 检查是否有内容
$status = git status --porcelain
if ($status.Count -eq 0) {
    Write-Warn "没有新文件需要提交"
} else {
    # 提交
    Write-Step "提交代码..."
    git commit -m "feat: initial FlashMall high-concurrency seckill system

- Spring Cloud microservice architecture
- Redis Lua atomic stock deduction (anti-oversell)
- RocketMQ async messaging + transaction + delay
- Sentinel flow control and circuit breaker
- MySQL optimistic lock
- Multi-level cache strategy
- Docker Compose one-click deployment
"
    Write-Success "代码已提交"
}

# 设置远程仓库
$RemoteUrl = "https://github.com/Whomes/$RepoName.git"

if ($IsNewRepo) {
    Write-Step "创建 GitHub 远程仓库..."
    
    if ($UseCurl) {
        # 使用 curl + API 创建仓库
        Write-Host "使用 GitHub API 创建仓库..."
        
        $body = @{
            name        = $RepoName
            description = "FlashMall - High-Concurrency E-Commerce Seckill Platform | Spring Cloud + Redis + RocketMQ | 10,000+ QPS"
            homepage    = "https://github.com"
            private     = $false
            has_issues  = $true
            has_wiki    = $true
            auto_init   = $false
        } | ConvertTo-Json
        
        try {
            $response = Invoke-RestMethod -Uri "https://api.github.com/user/repos" `
                -Method POST `
                -Headers @{
                    Authorization = "Bearer $Token"
                    Accept = "application/vnd.github+json"
                    "X-GitHub-Api-Version" = "2022-11-28"
                } `
                -Body $body `
                -ContentType "application/json" 2>$null
            
            Write-Success "GitHub 仓库创建成功: https://github.com/Whomes/$RepoName"
        } catch {
            Write-Warn "仓库可能已存在，或 Token 权限不足"
        }
    } else {
        # 使用 gh CLI
        gh repo create $RepoName --public --description "FlashMall - High-Concurrency E-Commerce Seckill Platform" --source . --push
    }
}

# 添加远程仓库
Write-Step "添加远程仓库..."
git remote remove origin 2>$null | Out-Null
git remote add origin "https://$Token@github.com/Whomes/$RepoName.git" 2>$null
Write-Success "远程仓库: $RemoteUrl"

# 推送
Write-Step "推送到 GitHub..."
git branch -M main
try {
    git push -u origin main --force 2>$null
    Write-Success "推送成功！"
} catch {
    Write-ErrorExit "推送失败: $_"
}

# 完成
Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "  🎉 发布成功！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "  仓库地址: https://github.com/Whomes/$RepoName" -ForegroundColor Cyan
Write-Host "  Clone:    git clone https://github.com/Whomes/$RepoName.git" -ForegroundColor Cyan
Write-Host ""
Write-Host "  下一步："
Write-Host "  1. 访问仓库，确认代码已上传"
Write-Host "  2. 添加 .env 文件配置环境变量（不要提交！）"
Write-Host "  3. 运行 docker-compose up -d 启动基础设施"
Write-Host "  4. mvn clean package -DskipTests 编译项目"
Write-Host "  5. 开始你的高并发压测之旅！"
Write-Host ""
