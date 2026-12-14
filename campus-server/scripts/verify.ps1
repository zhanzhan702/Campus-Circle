# =============================================================================
# 校园圈（校园信息与活动交互平台）后端 —— 端到端验收脚本
# 用法：pwsh -ExecutionPolicy Bypass -File .\scripts\verify.ps1
# 前提：后端已在 http://127.0.0.1:3100 运行
# =============================================================================
param([string]$Base = "http://127.0.0.1:3100")

$ErrorActionPreference = "Stop"
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }
$script:lines = New-Object System.Collections.Generic.List[string]
$script:failures = 0
$script:passes = 0

$work = Split-Path $PSScriptRoot -Parent
$outDir = Join-Path $PSScriptRoot "verify-output"
New-Item -ItemType Directory -Force $outDir | Out-Null

function Log([string]$msg) {
    $script:lines.Add($msg)
    Write-Output $msg
}

function Check([string]$name, [bool]$ok, [string]$detail = "") {
    if ($ok) {
        $script:passes++
        Log ("[PASS] {0}{1}" -f $name, $(if ($detail) { "  => " + $detail } else { "" }))
    } else {
        $script:failures++
        Log ("[FAIL] {0}{1}" -f $name, $(if ($detail) { "  => " + $detail } else { "" }))
    }
}

function CallApi {
    param(
        [string]$Method,
        [string]$Path,
        [object]$Body,
        [string]$Token
    )
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{
        Uri               = "$Base$Path"
        Method            = $Method
        Headers           = $headers
        SkipHttpErrorCheck = $true
        TimeoutSec        = 30
    }
    if ($null -ne $Body) {
        $params["Body"] = ($Body | ConvertTo-Json -Depth 12 -Compress)
        $params["ContentType"] = "application/json; charset=utf-8"
    }
    $resp = Invoke-WebRequest @params
    return [pscustomobject]@{ Status = [int]$resp.StatusCode; Content = $resp.Content }
}

function Json($resp) {
    if ($null -eq $resp -or [string]::IsNullOrWhiteSpace($resp.Content)) { return $null }
    return $resp.Content | ConvertFrom-Json
}

function SaveJson([string]$name, $resp) {
    $path = Join-Path $outDir $name
    [System.IO.File]::WriteAllText($path, [string]$resp.Content, [System.Text.Encoding]::UTF8)
}

function Login([string]$account, [string]$password) {
    $resp = CallApi "POST" "/api/auth/login" @{ account = $account; password = $password } $null
    if ($resp.Status -ne 200) { throw "登录失败：$account / $password（HTTP $($resp.Status)）$($resp.Content)" }
    return (Json $resp).token
}

Log "==============================================================="
Log " 校园圈后端验收（Spring Boot 4.1.2 / Java 17 / MySQL 8 / 端口 3100）"
Log (" 时间：" + (Get-Date -Format "yyyy-MM-dd HH:mm:ss"))
Log "==============================================================="

# ---------------------------------------------------------------- 1. 登录鉴权
Log "`n【1. 登录鉴权】"
$rStu = CallApi "POST" "/api/auth/login" @{ account = "20240101"; password = "123456" } $null
$jStu = Json $rStu
$studentToken = $jStu.token
Check "学生 20240101 林晓雨登录成功" ($rStu.Status -eq 200 -and [bool]$studentToken) "role=$($jStu.user.role), name=$($jStu.user.name)"

$rTeacher = CallApi "POST" "/api/auth/login" @{ account = "teacher"; password = "123456" } $null
$jTeacher = Json $rTeacher
$teacherToken = $jTeacher.token
Check "教师 teacher 陈思远登录成功" ($rTeacher.Status -eq 200 -and [bool]$teacherToken) "role=$($jTeacher.user.role), name=$($jTeacher.user.name)"

$rAdmin = CallApi "POST" "/api/auth/login" @{ account = "admin"; password = "123456" } $null
$jAdmin = Json $rAdmin
$adminToken = $jAdmin.token
Check "管理员 admin 登录成功" ($rAdmin.Status -eq 200 -and [bool]$adminToken) "role=$($jAdmin.user.role), name=$($jAdmin.user.name)"

$rWrong = CallApi "POST" "/api/auth/login" @{ account = "20240101"; password = "wrong-password" } $null
Check "错误密码返回 401" ($rWrong.Status -eq 401) "HTTP $($rWrong.Status), body=$($rWrong.Content)"
$rNoToken = CallApi "GET" "/api/auth/me" $null $null
Check "未登录访问 /api/auth/me 返回 401" ($rNoToken.Status -eq 401) "HTTP $($rNoToken.Status)"

$profile = Json (CallApi "GET" "/api/auth/me" $null $studentToken)
Check "/api/auth/me 返回完整资料" ($profile.account -eq "20240101" -and $null -ne $profile.points) "points=$($profile.points), college=$($profile.college)"

# ---------------------------------------------------------------- 2. 学生读取接口
Log "`n【2. 学生端读取接口】"
$rHome = CallApi "GET" "/api/home" $null $studentToken
$jHome = Json $rHome
SaveJson "home.json" $rHome
Check "GET /api/home 聚合正常" ($rHome.Status -eq 200 `
        -and $jHome.banners.Count -ge 1 -and $jHome.notices.Count -ge 1 `
        -and $jHome.activities.Count -le 4 -and $jHome.hotPosts.Count -le 3) `
    "banners=$($jHome.banners.Count), notices=$($jHome.notices.Count), activities=$($jHome.activities.Count), hotPosts=$($jHome.hotPosts.Count), stats=通知$($jHome.stats.notifications)/私信$($jHome.stats.messages)"
Check "/api/home 轮播图使用 /uploads/banner-*.jpg" ([bool]($jHome.banners | Where-Object { $_.image -like "/uploads/banner-*" })) "第一张=$($jHome.banners[0].image)"

$rPosts = CallApi "GET" "/api/posts?page=1&pageSize=10" $null $studentToken
$jPosts = Json $rPosts
SaveJson "posts-page1.json" $rPosts
$firstPost = $jPosts.list[0]
Check "GET /api/posts 分页列表" ($rPosts.Status -eq 200 -and $jPosts.total -ge 36 -and $jPosts.page -eq 1 -and $jPosts.pageSize -eq 10) "total=$($jPosts.total), 本页=$($jPosts.list.Count)"
Check "/api/posts 列表项字段完整" ($null -ne $firstPost.id -and $null -ne $firstPost.content `
        -and $null -ne $firstPost.images -and $firstPost.PSObject.Properties.Name -contains "liked" `
        -and $firstPost.PSObject.Properties.Name -contains "isMine" -and $null -ne $firstPost.user) `
    "id=$($firstPost.id), images=$($firstPost.images.Count), user=$($firstPost.user.name)"

$rTopics = CallApi "GET" "/api/topics" $null $studentToken
$jTopics = Json $rTopics
Check "GET /api/topics 返回 10 个话题" ($jTopics.Count -eq 10) (($jTopics | ForEach-Object { $_.name }) -join "、")

$rActs = CallApi "GET" "/api/activities?page=1&pageSize=20" $null $studentToken
$jActs = Json $rActs
SaveJson "activities.json" $rActs
$act0 = $jActs.list[0]
$displayStatuses = @("signup", "ongoing", "finished", "closed")
Check "GET /api/activities 列表" ($rActs.Status -eq 200 -and $jActs.total -eq 16) "total=$($jActs.total)"
Check "活动列表项字段完整（含 displayStatus/signupCount）" ($null -ne $act0.title -and $null -ne $act0.displayStatus `
        -and $displayStatuses -contains $act0.displayStatus -and $null -ne $act0.signupCount `
        -and $null -ne $act0.startTime -and $null -ne $act0.creatorId) `
    "title=$($act0.title), displayStatus=$($act0.displayStatus), signupCount=$($act0.signupCount)"
Check "活动列表包含进行中活动" ([bool]($jActs.list | Where-Object { $_.displayStatus -eq "ongoing" })) (($jActs.list | Where-Object { $_.displayStatus -eq "ongoing" } | ForEach-Object { $_.title }) -join "、")

$rConvs = CallApi "GET" "/api/messages/conversations" $null $studentToken
$jConvs = Json $rConvs
SaveJson "conversations.json" $rConvs
$totalUnread = ($jConvs | Measure-Object -Property unread -Sum).Sum
Check "GET /api/messages/conversations 返回 4 个会话" ($jConvs.Count -eq 4) (($jConvs | ForEach-Object { $_.otherUser.name + "(" + $_.unread + ")" }) -join "、")
Check "种子私信未读合计 2 条" ($totalUnread -eq 2) "未读合计=$totalUnread"

$rUnreadMsg = CallApi "GET" "/api/messages/unread-count" $null $studentToken
$jUnreadMsg = Json $rUnreadMsg
Check "GET /api/messages/unread-count" ($jUnreadMsg.count -eq 2) "count=$($jUnreadMsg.count)"

$rNotif = CallApi "GET" "/api/notifications?page=1&pageSize=20" $null $studentToken
$jNotif = Json $rNotif
SaveJson "notifications.json" $rNotif
Check "GET /api/notifications 返回 8 条演示通知" ($jNotif.total -eq 8) "total=$($jNotif.total), 本页=$($jNotif.list.Count)"
$rUnreadNotif = CallApi "GET" "/api/notifications/unread-count" $null $studentToken
$jUnreadNotif = Json $rUnreadNotif
Check "GET /api/notifications/unread-count = 2" ($jUnreadNotif.count -eq 2) "count=$($jUnreadNotif.count)"

# ---------------------------------------------------------------- 3. 我的数据
Log "`n【3. 我的 / 用户资料】"
$rOverview = CallApi "GET" "/api/my/overview" $null $studentToken
$jOverview = Json $rOverview
SaveJson "my-overview.json" $rOverview
Check "GET /api/my/overview 字段完整" ($null -ne $jOverview.posts -and $null -ne $jOverview.enrollments `
        -and $null -ne $jOverview.favorites -and $null -ne $jOverview.points -and $null -ne $jOverview.pendingPosts) `
    "posts=$($jOverview.posts), enrollments=$($jOverview.enrollments), favorites=$($jOverview.favorites), points=$($jOverview.points), unreadMessages=$($jOverview.unreadMessages)"

$rMyEnroll = CallApi "GET" "/api/my/enrollments" $null $studentToken
$jMyEnroll = Json $rMyEnroll
SaveJson "my-enrollments.json" $rMyEnroll
$e0 = $jMyEnroll[0]
Check "GET /api/my/enrollments 返回 4 条报名（含活动摘要）" ($jMyEnroll.Count -eq 4) "count=$($jMyEnroll.Count)"
Check "我的报名字段完整（activityTitle/displayStatus/evaluated）" ($null -ne $e0.activityTitle -and $null -ne $e0.displayStatus -and $null -ne $e0.evaluated -and $null -ne $e0.enrollStatus) `
    "第一条=$($e0.activityTitle) / $($e0.enrollStatus) / evaluated=$($e0.evaluated)"
Check "已结束活动已评价标记 evaluated=true" ([bool]($jMyEnroll | Where-Object { $_.evaluated -eq $true })) (($jMyEnroll | Where-Object { $_.evaluated -eq $true } | ForEach-Object { $_.activityTitle }) -join "、")

$rMyFav = CallApi "GET" "/api/my/favorites" $null $studentToken
$jMyFav = Json $rMyFav
SaveJson "my-favorites.json" $rMyFav
Check "GET /api/my/favorites 返回收藏数组" ($jMyFav.Count -eq 5 -and $jMyFav[0].targetType -in @("post", "activity")) "count=$($jMyFav.Count), targetType=$($jMyFav[0].targetType)"
$rMyEval = CallApi "GET" "/api/my/evaluations" $null $studentToken
$jMyEval = Json $rMyEval
Check "GET /api/my/evaluations 返回我的评价" ($jMyEval.Count -ge 1 -and $null -ne $jMyEval[0].activityTitle) "count=$($jMyEval.Count), 第一条=$($jMyEval[0].activityTitle) / $($jMyEval[0].score) 分"

$teacherId = $jTeacher.user.id
$rUserProfile = CallApi "GET" "/api/users/$teacherId" $null $studentToken
$jUserProfile = Json $rUserProfile
Check "GET /api/users/{id} 公开资料" ($rUserProfile.Status -eq 200 -and $null -ne $jUserProfile.postCount -and $jUserProfile.account -eq "teacher") "name=$($jUserProfile.name), postCount=$($jUserProfile.postCount)"

# ---------------------------------------------------------------- 4. 动态发布 - 审核闭环
Log "`n【4. 学生发动态 -> 待审核 -> 管理员审核 -> 广场可见】"
$uniqueContent = "验收测试动态-" + (Get-Date -Format "HHmmss")
$rCreatePost = CallApi "POST" "/api/posts" @{ content = $uniqueContent; images = @("/uploads/post-01.jpg"); topic = "校园日常"; type = "normal" } $studentToken
$jCreatePost = Json $rCreatePost
$newPostId = $jCreatePost.id
Check "学生发布动态成功且 status=pending" ($rCreatePost.Status -eq 200 -and $jCreatePost.status -eq "pending") "id=$newPostId, status=$($jCreatePost.status)"

$rAdminPending = CallApi "GET" "/api/admin/posts?status=pending&pageSize=100" $null $adminToken
$jAdminPending = Json $rAdminPending
SaveJson "admin-pending-posts.json" $rAdminPending
Check "管理员 /api/admin/posts 能看到待审核动态" ($jAdminPending.total -ge 1 -and [bool]($jAdminPending.list | Where-Object { $_.id -eq $newPostId })) "pending total=$($jAdminPending.total)"

$rReview = CallApi "POST" "/api/admin/posts/$newPostId/review" @{ action = "approve"; reason = "" } $adminToken
$jReview = Json $rReview
Check "管理员审核通过 approve" ($rReview.Status -eq 200 -and $jReview.status -eq "approved") "status=$($jReview.status)"

$rPostsAfter = CallApi "GET" "/api/posts?page=1&pageSize=100" $null $studentToken
$jPostsAfter = Json $rPostsAfter
Check "审核通过后动态出现在 /api/posts" ([bool]($jPostsAfter.list | Where-Object { $_.id -eq $newPostId })) ("total=" + $jPostsAfter.total)

$rUnreadNotif2 = CallApi "GET" "/api/notifications/unread-count" $null $studentToken
$jUnreadNotif2 = Json $rUnreadNotif2
Check "审核通过后作者收到 type=admin 通知（未读 +1）" ($jUnreadNotif2.count -eq ($jUnreadNotif.count + 1)) "未读通知 $($jUnreadNotif.count) -> $($jUnreadNotif2.count)"
$rNotifLatest = CallApi "GET" "/api/notifications?page=1&pageSize=1" $null $studentToken
$jNotifLatest = Json $rNotifLatest
Check "最新通知 type=admin 且关联该动态" ($jNotifLatest.list[0].type -eq "admin" -and $jNotifLatest.list[0].refType -eq "post" -and $jNotifLatest.list[0].refId -eq $newPostId) "type=$($jNotifLatest.list[0].type), title=$($jNotifLatest.list[0].title)"

# ---------------------------------------------------------------- 5. 活动报名-签到-评价闭环
Log "`n【5. 活动报名 -> 签到（signinCode）-> 评价】"
$myEnrolledIds = @($jMyEnroll | ForEach-Object { $_.activityId })
$rSignupActs = CallApi "GET" "/api/activities?status=signup&pageSize=50" $null $studentToken
$jSignupActs = Json $rSignupActs
$targetAct = $jSignupActs.list | Where-Object { $myEnrolledIds -notcontains $_.id -and $_.needSignin -eq $true } | Select-Object -First 1
Check "找到可报名的签到活动" ($null -ne $targetAct) "活动：$($targetAct.title)（id=$($targetAct.id)）"
$actId = $targetAct.id

$rActDetail = CallApi "GET" "/api/activities/$actId" $null $studentToken
$jActDetail = Json $rActDetail
SaveJson "activity-detail-before.json" $rActDetail
$signinCode = $jActDetail.signinCode
$actPoints = $jActDetail.points
Check "活动详情包含 signinCode 与报名状态" ($null -ne $signinCode -and $jActDetail.enrolled -eq $false) "signinCode=$signinCode, points=$actPoints, displayStatus=$($jActDetail.displayStatus)"

$pointsBefore = (Json (CallApi "GET" "/api/auth/me" $null $studentToken)).points
$rEnroll = CallApi "POST" "/api/activities/$actId/enroll" @{ remark = "验收测试报名" } $studentToken
$jEnroll = Json $rEnroll
Check "报名成功" ($rEnroll.Status -eq 200 -and $jEnroll.status -eq "enrolled") "enrollmentId=$($jEnroll.id), status=$($jEnroll.status)"
$rEnrollAgain = CallApi "POST" "/api/activities/$actId/enroll" @{ remark = "重复报名" } $studentToken
Check "重复报名返回 400" ($rEnrollAgain.Status -eq 400) "HTTP $($rEnrollAgain.Status), msg=$(($rEnrollAgain.Content | ConvertFrom-Json).message)"

$rCheckinBad = CallApi "POST" "/api/activities/$actId/checkin" @{ code = "0000" } $studentToken
Check "错误签到码返回 400" ($rCheckinBad.Status -eq 400) "HTTP $($rCheckinBad.Status), msg=$(($rCheckinBad.Content | ConvertFrom-Json).message)"
$rCheckin = CallApi "POST" "/api/activities/$actId/checkin" @{ code = "$signinCode" } $studentToken
$jCheckin = Json $rCheckin
Check "使用 4/6 位 signinCode 签到成功" ($rCheckin.Status -eq 200 -and $jCheckin.status -eq "checked_in") "status=$($jCheckin.status), 获得积分=$($jCheckin.points)"
$pointsAfter = $jCheckin.totalPoints
Check "签到后按活动 points 加积分" ($pointsAfter -eq ($pointsBefore + $actPoints)) "积分 $pointsBefore -> $pointsAfter（+$actPoints）"

$rEval = CallApi "POST" "/api/activities/$actId/evaluate" @{ score = 5; content = "活动组织得很好，收获很多！" } $studentToken
$jEval = Json $rEval
Check "已签到学生评价成功" ($rEval.Status -eq 200 -and $jEval.score -eq 5) "score=$($jEval.score)"
$rEvalAgain = CallApi "POST" "/api/activities/$actId/evaluate" @{ score = 4; content = "重复评价" } $studentToken
Check "重复评价返回 400" ($rEvalAgain.Status -eq 400) "HTTP $($rEvalAgain.Status), msg=$(($rEvalAgain.Content | ConvertFrom-Json).message)"
$rEvalList = CallApi "GET" "/api/activities/$actId/evaluations" $null $studentToken
$jEvalList = Json $rEvalList
SaveJson "activity-evaluations.json" $rEvalList
Check "评价列表展示评价内容" ($jEvalList.Count -ge 1 -and $jEvalList[0].content -eq "活动组织得很好，收获很多！") "count=$($jEvalList.Count)"

$rActDetail2 = CallApi "GET" "/api/activities/$actId" $null $studentToken
$jActDetail2 = Json $rActDetail2
SaveJson "activity-detail-after.json" $rActDetail2
Check "活动详情展示 enrolled / enrollment / averageScore" ($jActDetail2.enrolled -eq $true `
        -and $jActDetail2.enrollment.status -eq "checked_in" -and $jActDetail2.averageScore -eq 5.0) `
    "enrolled=$($jActDetail2.enrolled), averageScore=$($jActDetail2.averageScore)"

$rParticipants = CallApi "GET" "/api/activities/$actId/participants" $null $teacherToken
$jParticipants = Json $rParticipants
SaveJson "activity-participants.json" $rParticipants
$demoInList = $jParticipants | Where-Object { $_.user.name -eq "林晓雨" }
Check "教师查看报名名单包含签到学生" ($rParticipants.Status -eq 200 -and $null -ne $demoInList -and $demoInList.status -eq "checked_in") "名单人数=$($jParticipants.Count)，林晓雨状态=$($demoInList.status)"
Check "名单项字段完整（user/remark/signinTime）" ($null -ne $jParticipants[0].user.name -and $null -ne $demoInList.signinTime) "signinTime=$($demoInList.signinTime)"

$rStats = CallApi "GET" "/api/activities/$actId/statistics" $null $teacherToken
$jStats = Json $rStats
SaveJson "activity-statistics.json" $rStats
Check "教师查看签到统计真实统计" ($null -ne $jStats.signupCount -and $null -ne $jStats.checkedInCount `
        -and $null -ne $jStats.notCheckedCount -and $null -ne $jStats.rate -and $null -ne $jStats.pointsTotal) `
    "signupCount=$($jStats.signupCount), checkedInCount=$($jStats.checkedInCount), rate=$($jStats.rate)%, pointsTotal=$($jStats.pointsTotal)"

# ---------------------------------------------------------------- 6. 私信未读 +1
Log "`n【6. 私信：发送后对方未读 +1】"
$targetConv = $jConvs | Where-Object { $_.otherUser.name -eq "张浩然" } | Select-Object -First 1
Check "找到与张浩然的会话" ($null -ne $targetConv) "conversationId=$($targetConv.id), 原未读=$($targetConv.unread)"
$zhToken = Login "20240102" "123456"
$rZhConvsBefore = CallApi "GET" "/api/messages/conversations" $null $zhToken
$jZhConvsBefore = Json $rZhConvsBefore
$zhConvBefore = $jZhConvsBefore | Where-Object { $_.otherUser.name -eq "林晓雨" } | Select-Object -First 1
$zhUnreadBefore = if ($null -ne $zhConvBefore) { $zhConvBefore.unread } else { 0 }

$msgContent = "验收私信-" + (Get-Date -Format "HHmmss")
$rSend = CallApi "POST" "/api/messages/conversations/$($targetConv.id)/messages" @{ content = $msgContent; type = "text" } $studentToken
$jSend = Json $rSend
Check "学生发送私信成功（isMine=true）" ($rSend.Status -eq 200 -and $jSend.isMine -eq $true) "messageId=$($jSend.id), content=$($jSend.content)"

$rZhConvsAfter = CallApi "GET" "/api/messages/conversations" $null $zhToken
$jZhConvsAfter = Json $rZhConvsAfter
$zhConvAfter = $jZhConvsAfter | Where-Object { $_.otherUser.name -eq "林晓雨" } | Select-Object -First 1
$zhUnreadAfter = $zhConvAfter.unread
$rZhUnread = CallApi "GET" "/api/messages/unread-count" $null $zhToken
$jZhUnread = Json $rZhUnread
Check "对方会话未读 +1" ($zhUnreadAfter -eq ($zhUnreadBefore + 1)) "张浩然未读 $zhUnreadBefore -> $zhUnreadAfter"
Check "对方私信未读总数 = 1" ($jZhUnread.count -eq 1) "count=$($jZhUnread.count)"

$rZhMsgs = CallApi "GET" "/api/messages/conversations/$($zhConvAfter.id)/messages?page=1&pageSize=50" $null $zhToken
$jZhMsgs = Json $rZhMsgs
SaveJson "messages-zhang.json" $rZhMsgs
$rZhUnread2 = CallApi "GET" "/api/messages/unread-count" $null $zhToken
$jZhUnread2 = Json $rZhUnread2
Check "进入消息列表后未读清零" ($jZhUnread2.count -eq 0) "读取消息 $($jZhMsgs.list.Count) 条后未读=0"

# ---------------------------------------------------------------- 7. 图片上传 + 静态访问
Log "`n【7. 图片上传与 /uploads 静态访问】"
Push-Location $work
try {
    $uploadRaw = & curl.exe -s -X POST "$Base/api/upload" -H "Authorization: Bearer $studentToken" -F "file=@uploads/post-01.jpg"
    $upload = $uploadRaw | ConvertFrom-Json
} finally {
    Pop-Location
}
Check "POST /api/upload 返回 /uploads/ 地址" ($null -ne $upload.url -and $upload.url -match "^/uploads/[0-9a-f]{32}\.jpg$") "url=$($upload.url)"
$staticCheck = & curl.exe -s -o NUL -w "%{http_code}|%{content_type}" "$Base$($upload.url)"
Check "上传文件可通过 /uploads/** 静态访问" ($staticCheck -like "200|image/jpeg*") "HTTP $staticCheck"
$staticCheck2 = & curl.exe -s -o NUL -w "%{http_code}|%{size_download}" "$Base/uploads/cover-01.jpg"
Check "预置图片 /uploads/cover-01.jpg 可访问" ($staticCheck2 -like "200|*") "HTTP $staticCheck2"
$rUploadNoAuth = & curl.exe -s -o NUL -w "%{http_code}" -X POST "$Base/api/upload" -F "file=@uploads/post-01.jpg"
Check "未登录上传返回 401" ($rUploadNoAuth -eq "401") "HTTP $rUploadNoAuth"

# ---------------------------------------------------------------- 8. 管理员统计 / 公告 / CORS
Log "`n【8. 管理员统计、公告、CORS】"
$rAdminStats = CallApi "GET" "/api/admin/statistics" $null $adminToken
$jAdminStats = Json $rAdminStats
SaveJson "admin-statistics.json" $rAdminStats
Check "GET /api/admin/statistics 真实统计" ($jAdminStats.users -eq 23 -and $jAdminStats.posts -ge 37 -and $jAdminStats.activities -eq 16 -and $null -ne $jAdminStats.pendingPosts) `
    "users=$($jAdminStats.users), posts=$($jAdminStats.posts), activities=$($jAdminStats.activities), pendingPosts=$($jAdminStats.pendingPosts)"

$rAdminUsers = CallApi "GET" "/api/admin/users?page=1&pageSize=50" $null $adminToken
$jAdminUsers = Json $rAdminUsers
Check "GET /api/admin/users 用户列表" ($rAdminUsers.Status -eq 200 -and $jAdminUsers.total -eq 23) "total=$($jAdminUsers.total)"

$rAnn = CallApi "GET" "/api/announcements?page=1&pageSize=10" $null $studentToken
$jAnn = Json $rAnn
SaveJson "announcements.json" $rAnn
Check "GET /api/announcements 返回 4 条公告" ($jAnn.total -eq 4) "total=$($jAnn.total)"
$rBanner = CallApi "GET" "/api/announcements?banner=1&pageSize=10" $null $studentToken
$jBanner = Json $rBanner
Check "banner=1 只返回 3 条轮播" ($jBanner.total -eq 3 -and [bool]($jBanner.list | Where-Object { $_.type -eq "banner" })) "total=$($jBanner.total)"

$preStr = (& curl.exe -s -i -X OPTIONS "$Base/api/posts" -H "Origin: http://localhost:5173" -H "Access-Control-Request-Method: GET" -H "Access-Control-Request-Headers: authorization") -join "`n"
Check "CORS 允许所有来源" ($preStr -match "Access-Control-Allow-Origin: \*") "Access-Control-Allow-Origin: *"

# ---------------------------------------------------------------- 汇总
Log "`n==============================================================="
Log (" 验收结果：PASS {0} 项，FAIL {1} 项" -f $script:passes, $script:failures)
Log "==============================================================="
Log ""
Log "种子账号：学生 20240101/123456（林晓雨）、教师 teacher/123456（陈思远）、管理员 admin/123456"
Log "数据库：campus_community（12 张表）"
Log "详细响应报文：scripts/verify-output/*.json"

$reportPath = Join-Path $PSScriptRoot "verify-report.txt"
[System.IO.File]::WriteAllLines($reportPath, $script:lines, [System.Text.Encoding]::UTF8)
Write-Output "报告已写入：$reportPath"

if ($script:failures -gt 0) { exit 1 } else { exit 0 }
