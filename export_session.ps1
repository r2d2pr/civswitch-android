# Export Antigravity Conversation Session and Project
$ConversationId = "7f8a40e2-fc7f-4c29-afc1-bc208854d428"
$AppData = "$env:USERPROFILE\.gemini\antigravity"
$ProjectDir = "$PSScriptRoot"
$ExportDir = "$env:USERPROFILE\Desktop\CivSwitch_Antigravity_Export"

Write-Host "Creating export package at: $ExportDir" -ForegroundColor Cyan
New-Item -ItemType Directory -Path "$ExportDir\antigravity_session\conversations" -Force | Out-Null
New-Item -ItemType Directory -Path "$ExportDir\antigravity_session\brain" -Force | Out-Null
New-Item -ItemType Directory -Path "$ExportDir\project" -Force | Out-Null

# 1. Copy Conversation DB
Write-Host "Exporting conversation database..." -ForegroundColor Yellow
Copy-Item "$AppData\conversations\$ConversationId.db*" -Destination "$ExportDir\antigravity_session\conversations\" -Force

# 2. Copy Brain (Artifacts, Transcripts, Logs)
Write-Host "Exporting brain and transcripts..." -ForegroundColor Yellow
Copy-Item "$AppData\brain\$ConversationId" -Destination "$ExportDir\antigravity_session\brain\" -Recurse -Force

# 3. Copy Project Workspace
Write-Host "Exporting project workspace..." -ForegroundColor Yellow
Copy-Item "$ProjectDir\*" -Destination "$ExportDir\project\" -Recurse -Force -Exclude "build", ".gradle"

Write-Host "`nExport completed successfully!" -ForegroundColor Green
Write-Host "Folder: $ExportDir"
Write-Host "`nTo restore on your personal computer:" -ForegroundColor Cyan
Write-Host "1. Copy the contents of 'antigravity_session\conversations' to '%USERPROFILE%\.gemini\antigravity\conversations\'"
Write-Host "2. Copy the contents of 'antigravity_session\brain' to '%USERPROFILE%\.gemini\antigravity\brain\'"
Write-Host "3. Place the 'project' folder wherever you want on your personal PC and open it in Antigravity!"
