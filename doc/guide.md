# Background information
- this project is "youkaishomcoming" on 1.20.1 (this specific branch "main")
- there is an intermediate version at "1.20/dev" branch used for co-development of contents with "youkaisfeasts", which is on branch "1.20/lite". 
  - Any contents aiming for both youkaishomecoming and youkaisfeasts will be developed in dev and then merged into main and lite.
- 1.21 is dead branch, and 1.21/lite is the youkaisfeasts version on 1.21.1
- There is a danmaku system and fastprojectileapi code in main branch, which is later extracted into their own lib mod in 1.21.1, used for gensokyolegacy, and then backported to 1.20.1
  - this content is causing conflict with gensokyolegacy in 1.20.1 because of package clash
- you can find fast projectile api, danmaku api, and gensokyolegacy code in ~/git/touhou/
  - The 1.20.1 versions of libs have suffix of "-1.20", while the 1.21.1 repos have no suffix
  - The 1.20.1 GensokyoLegacy code has "-backport" suffix
- You can reference AGENTS.md in GensokyoLegacy repos for setup information

# Target
- study how currently this branch use fastprojectileapi and danmakuapi
- analyze the difference between the codebase of the fastprojectileapi and damnaku in this branch vs the 1.20.1 lib
- plan a port that switch this project to use fastprojectileapi and danmakuapi for compatibility with gensokyolegacy
- list out all necessary modifications to danmaku API in terms of new events or hooks.