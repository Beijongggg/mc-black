# GitHub Issues

任务和规格都建为 GitHub Issue。用 `gh` 操作，每次会话首次建单前用
`gh repo view --json nameWithOwner` 核对目标为 `Beijongggg/mc-black`。
目标不符时先确认，避免误写上游。

**PRs as a request surface: no.** 外部 PR 不进入分流队列。
遇到单独的编号，先用 `gh pr view <n>` 判断是否为 PR。

## 常用操作

- 发布用 `gh issue create --title "标题" --body-file -`，从标准输入传入正文。
- 读取用 `gh issue view <n> --json number,title,body,labels,comments`。
- 查询用 `gh issue list --state open`，按需加 `--label`。
- 分流用 `gh issue edit <n>` 的 `--add-label` 和 `--remove-label`。
- 用 `gh issue comment <n> --body "说明"` 留言，再用 `gh issue close <n>` 关闭。

## Wayfinding operations

- 地图用 `wayfinder:map`，子任务用 `wayfinder:research`、`wayfinder:prototype`、
  `wayfinder:grilling` 或 `wayfinder:task`。这些 Issue 不加分流标签。
- 使用 GitHub 原生子任务和依赖。以下路径相对 `repos/Beijongggg/mc-black/`，
  用 `gh api` 调用。参数中的数值 ID 从 `GET issues/<n>` 的 `.id` 读取。
  - 挂接子任务用 `POST issues/<map>/sub_issues`，传 `-F sub_issue_id=<子任务ID>`。
  - 添加依赖用 `POST issues/<child>/dependencies/blocked_by`，传 `-F issue_id=<阻塞项ID>`。
- 分页读取 `GET issues/<map>/sub_issues`，按地图顺序取首个开放、无人认领且
  `issue_dependencies_summary.blocked_by` 为 0 的子任务。
- 原生关系不可用时，改用地图清单、子任务正文的 `Part of #<map>` 和
  `Blocked by: #<n>`。所有阻塞项关闭后才能认领。
- 先只读检查，首次写入用 `gh issue edit <n> --add-assignee @me` 认领。
  完成时留言记录答案，关闭子任务，再把摘要和链接补到地图的 `## Decisions so far`。
