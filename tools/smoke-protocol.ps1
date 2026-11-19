# LANCord protocol smoke test — chay khi server dang bat.
# Kiem tra end-to-end: login -> conversations -> history -> gui DM -> friends -> groups -> join requests.
# Dung: powershell -ExecutionPolicy Bypass -File tools\smoke-protocol.ps1 [-ServerHost 127.0.0.1] [-Port 8899] [-Username 1] [-Password 1]

param(
    [string]$ServerHost = "127.0.0.1",
    [int]$Port = 8888,
    [string]$Username = "1",
    [string]$Password = "1"
)

$ErrorActionPreference = "Stop"
# Luu y: PowerShell khong phan biet hoa/thuong -> khong duoc dat bien dem la $pass (trung $Password cu).
$script:passedCount = 0
$script:failedCount = 0

function Assert-True($name, $condition, $detail) {
    if ($condition) {
        Write-Output "PASS  $name"
        $script:passedCount++
    } else {
        Write-Output ("FAIL  {0}  -> {1}" -f $name, $detail)
        $script:failedCount++
    }
}

function New-Connection {
    $client = New-Object System.Net.Sockets.TcpClient
    $client.Connect($ServerHost, $Port)
    $stream = $client.GetStream()
    $encoding = New-Object System.Text.UTF8Encoding($false)
    $writer = New-Object System.IO.StreamWriter($stream, $encoding)
    $writer.NewLine = "`n"
    $writer.AutoFlush = $true
    return @{ Client = $client; Writer = $writer; Stream = $stream; Encoding = $encoding; Buffer = (New-Object System.Text.StringBuilder) }
}

function Send-Json($conn, $payload) {
    $json = ($payload | ConvertTo-Json -Compress -Depth 10)
    $conn.Writer.WriteLine($json)
}

# Doc byte truc tiep tu NetworkStream: StreamReader buffer them du lieu nen DataAvailable
# tra ve false trong khi van con dong chua doc -> phai doc o muc byte.
function Read-Messages($conn, $waitMs = 1200) {
    $bytes = New-Object byte[] 8192
    $deadline = (Get-Date).AddMilliseconds($waitMs)
    while ((Get-Date) -lt $deadline) {
        if ($conn.Stream.DataAvailable) {
            $read = $conn.Stream.Read($bytes, 0, $bytes.Length)
            if ($read -gt 0) {
                [void]$conn.Buffer.Append($conn.Encoding.GetString($bytes, 0, $read))
            }
        } else {
            Start-Sleep -Milliseconds 25
        }
    }

    $messages = @()
    $text = $conn.Buffer.ToString()
    $lastNewline = $text.LastIndexOf("`n")
    if ($lastNewline -ge 0) {
        $complete = $text.Substring(0, $lastNewline)
        [void]$conn.Buffer.Clear()
        [void]$conn.Buffer.Append($text.Substring($lastNewline + 1))
        foreach ($line in ($complete -split "`n")) {
            $trimmed = $line.Trim()
            if ($trimmed) {
                try { $messages += ($trimmed | ConvertFrom-Json) } catch { }
            }
        }
    }
    return $messages
}

function Find-Message($messages, $type) {
    $messages | Where-Object { $_.type -eq $type } | Select-Object -First 1
}

Write-Output ("== LANCord smoke: {0}:{1} as {2} ==" -f $ServerHost, $Port, $Username)

$conn = New-Connection
Send-Json $conn @{ type = "LOGIN"; payload = @{ username = $Username; password = $Password } }
$loginMessages = Read-Messages $conn 1500
$login = Find-Message $loginMessages "LOGIN_RESP"
Assert-True "login -> LOGIN_RESP" ($null -ne $login) (($loginMessages | ForEach-Object { $_.type }) -join ",")
if ($null -eq $login) {
    $conn.Client.Close()
    exit 1
}
Assert-True "login payload has id + username" ($login.payload.id -gt 0 -and $login.payload.username) ($login.payload | ConvertTo-Json -Compress)

Send-Json $conn @{ type = "GET_CONVERSATIONS"; payload = @{} }
$convMessages = Read-Messages $conn 1500
$conversations = Find-Message $convMessages "CONVERSATIONS_RESP"
Assert-True "conversations -> CONVERSATIONS_RESP" ($null -ne $conversations) (($convMessages | ForEach-Object { $_.type }) -join ",")

$peerId = 0
if ($conversations -and $conversations.payload.conversations) {
    $dm = $conversations.payload.conversations | Where-Object { $_.contextType -eq "DM" } | Select-Object -First 1
    if ($dm) { $peerId = [int]$dm.contextId }
}
if ($peerId -eq 0) { $peerId = 2 }

Send-Json $conn @{ type = "GET_CHAT_HISTORY"; payload = @{ type = "DM"; receiverId = $peerId; limit = 50 } }
$historyMessages = Read-Messages $conn 1500
$history = Find-Message $historyMessages "CHAT_HISTORY_RESP"
Assert-True "history -> CHAT_HISTORY_RESP (server nhan receiverId)" ($null -ne $history) (($historyMessages | ForEach-Object { $_.type }) -join ",")

$stamp = (Get-Date).ToString("HH:mm:ss")
Send-Json $conn @{ type = "SEND_DM"; payload = @{ receiverId = $peerId; content = "smoke $stamp" } }
$sendMessages = Read-Messages $conn 1800
$notify = Find-Message $sendMessages "NEW_MESSAGE_NOTIFY"
Assert-True "send DM -> NEW_MESSAGE_NOTIFY echo" ($null -ne $notify) (($sendMessages | ForEach-Object { $_.type }) -join ",")

if ($notify) {
    Send-Json $conn @{ type = "MARK_READ"; payload = @{ contextType = "DM"; contextId = $peerId; lastMessageId = $notify.payload.id } }
    $readMessages = Read-Messages $conn 1200
    Assert-True "mark read -> UNREAD_UPDATE" ($null -ne (Find-Message $readMessages "UNREAD_UPDATE")) (($readMessages | ForEach-Object { $_.type }) -join ",")
}

Send-Json $conn @{ type = "FRIEND_LIST_REQ"; payload = @{} }
$friendMessages = Read-Messages $conn 1500
Assert-True "friends -> FRIEND_LIST_RESP" ($null -ne (Find-Message $friendMessages "FRIEND_LIST_RESP")) (($friendMessages | ForEach-Object { $_.type }) -join ",")

Send-Json $conn @{ type = "GROUP_SEARCH_REQ"; payload = @{ query = ""; onlyPublic = $false } }
$groupMessages = Read-Messages $conn 1800
$groups = Find-Message $groupMessages "GROUP_SEARCH_RESP"
Assert-True "groups -> GROUP_SEARCH_RESP" ($null -ne $groups) (($groupMessages | ForEach-Object { $_.type }) -join ",")

$groupId = 0
if ($groups -and $groups.payload.groups) {
    $joined = $groups.payload.groups | Where-Object { $_.membership -and $_.membership -ne "NONE" } | Select-Object -First 1
    if ($joined) { $groupId = [int]$joined.id }
}
if ($groupId -gt 0) {
    Send-Json $conn @{ type = "GROUP_MEMBERS_REQ"; payload = @{ groupId = $groupId } }
    $memberMessages = Read-Messages $conn 1500
    Assert-True "members -> GROUP_MEMBERS_RESP" ($null -ne (Find-Message $memberMessages "GROUP_MEMBERS_RESP")) (($memberMessages | ForEach-Object { $_.type }) -join ",")

    Send-Json $conn @{ type = "GROUP_JOIN_REQUESTS_REQ"; payload = @{ groupId = $groupId } }
    $requestMessages = Read-Messages $conn 1500
    Assert-True "join requests -> GROUP_JOIN_REQUESTS_RESP" ($null -ne (Find-Message $requestMessages "GROUP_JOIN_REQUESTS_RESP")) (($requestMessages | ForEach-Object { $_.type }) -join ",")
} else {
    Write-Output "SKIP  members/join-requests (tai khoan chua thuoc group nao)"
}

# --- Media: xin cap IP multicast de share man hinh ---
Send-Json $conn @{ type = "STREAM_START"; payload = @{ channelId = 1; groupId = 1; contextType = "GROUP" } }
$streamMessages = Read-Messages $conn 1500
$streamStarted = Find-Message $streamMessages "STREAM_STARTED"
Assert-True "stream start -> STREAM_STARTED" ($null -ne $streamStarted) (($streamMessages | ForEach-Object { $_.type }) -join ",")
if ($streamStarted) {
    Assert-True "STREAM_STARTED co multicastIp + senderId" `
        ($streamStarted.payload.multicastIp -and $streamStarted.payload.senderId -ge 0) `
        ($streamStarted.payload | ConvertTo-Json -Compress -Depth 4)
    Send-Json $conn @{ type = "STREAM_STOP"; payload = @{ channelId = 1; groupId = 1; senderId = $streamStarted.payload.senderId; contextType = "GROUP" } }
    Read-Messages $conn 600 | Out-Null
}

# --- File: upload nho -> UPLOAD_FILE_RESP -> FILE_UPLOAD_COMPLETE ---
$fileBytes = [System.Text.Encoding]::UTF8.GetBytes("lanccord smoke file")
Send-Json $conn @{ type = "UPLOAD_FILE_INIT"; payload = @{ filename = "smoke.txt"; size = $fileBytes.Length; contextType = "DM"; contextId = $peerId } }
$uploadMessages = Read-Messages $conn 1500
$uploadResp = Find-Message $uploadMessages "UPLOAD_FILE_RESP"
Assert-True "upload init -> UPLOAD_FILE_RESP" ($null -ne $uploadResp) (($uploadMessages | ForEach-Object { $_.type }) -join ",")
if ($uploadResp) {
    $base64 = [Convert]::ToBase64String($fileBytes)
    Send-Json $conn @{ type = "FILE_CHUNK"; payload = @{ fileId = $uploadResp.payload.id; chunk = $base64 } }
    $completeMessages = Read-Messages $conn 1800
    Assert-True "file chunk -> FILE_UPLOAD_COMPLETE" ($null -ne (Find-Message $completeMessages "FILE_UPLOAD_COMPLETE")) (($completeMessages | ForEach-Object { $_.type }) -join ",")
}

$conn.Client.Close()
Write-Output ("== Ket qua: {0} PASS / {1} FAIL ==" -f $script:passedCount, $script:failedCount)
if ($script:failedCount -gt 0) { exit 1 }
exit 0
