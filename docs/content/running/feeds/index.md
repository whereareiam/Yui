---
title: Feeds
description: Post releases, pull requests, pushes and news from GitHub, Forgejo, Modrinth and news feeds into your channels.
---

Feeds posts what happens elsewhere into your channels: a release on GitHub, a pull request merged on Forgejo, a new version on Modrinth, an article in a news feed. You set it up with routes that say which events go to which channel, and how they are posted. Where an event comes from is a source, each a plugin of its own beside Feeds:

```text
plugins/
  plugin-feeds.jar           routes events to channels
  plugin-feeds-github.jar    a GitHub App's webhooks
  plugin-feeds-forgejo.jar   Forgejo's webhooks
  plugin-feeds-modrinth.jar  new versions of Modrinth projects, looked at every 30 minutes
  plugin-feeds-rss.jar       entries of RSS and Atom feeds, looked at every 30 minutes
```

Add Feeds and the sources you use. GitHub and Forgejo send their events to Yui, so they need Yui's [web endpoint](#receiving-webhooks); Modrinth and news feeds are looked at by Yui and need nothing more.

## Routes

Routes are the files in `plugins/feeds/routes/`. Split them into as many files and subfolders as you like and name them as you like: Yui reads them all, each file a list of routes by name.

```yaml
# plugins/feeds/routes/releases.yml
identica:
  when:
    - feeds:project: [whereareiam/Identica]
  events: [release.published]
  channel: announcements
  look: announcement
  mention: identica
releases:
  when:
    - feeds:visibility: public
  events: [release]
  channel: announcements
```

```yaml
# plugins/feeds/routes/development.yml
reviews:
  when:
    - feeds:project: ["whereareiam/*"]
  events: [pull_request.merged, pull_request.changes_requested]
  channel: development
development:
  events: [push, pull_request, issue, comment, workflow_failed]
  channel: development
  as: service
stars:
  events: [star, fork]
  channel: development
  digest: 1d
```

`plugins/feeds/settings.yml` holds whose events nobody reads; how posts look is `style/embeds.yml`'s (see [Shaping posts](#shaping-posts)):

```yaml
# plugins/feeds/settings.yml
ignored-senders: ["dependabot[bot]", "renovate[bot]", "github-actions[bot]"]
```

| Setting | Means | Default |
| --- | --- | --- |
| `events` | The events the route takes: a kind, which takes its every action, or `kind.action` for one action. A list posts them with Feeds' own embeds; a map gives each the embed it is posted with (see [Shaping posts](#shaping-posts)). | required |
| `channel` | Where it posts, an [Atlas](../atlas/index.md) name or an id. | required |
| `when` | Conditions about the event, all of which hold for the route to take it. | every event |
| `digest` | For stars, forks and watches: sum them up for this long, then post them at once. | each is posted |
| `look` | How the route posts: `embed`, or `announcement` for a route that takes releases alone (see [Announcements](#announcements)). | `embed` |
| `mention` | A role its posts ping, an Atlas name or an id. Only this role is pinged, whatever a post's text says. | nobody |
| `as` | Whom its posts show as their author: `yui`, or `service` for the service each event comes from, such as GitHub with its logo (see [Posting as the service](#posting-as-the-service)). | `yui` |
| `ignored-senders` | Whose events are posted nowhere, by their name at the service, in any case. | the three bots above |

Each channel gets an event once: of the routes that post to one channel, the first that takes the event posts it. The routes are in the order of their files' paths (`development.yml` before `releases.yml`, `products/identica.yml` after both), then in the order of each file. Above, a merged pull request of `whereareiam/Yui` is posted by `reviews` and not again by `development`; one of another account is posted by `development`. An Identica release is posted by `identica` and not again by `releases`. A route's name is taken once across all files. A route that names a channel, a role or a condition that does not exist, or posts with an embed that has a fault, stops Feeds from starting, and `/yui reload` keeps the routes that ran.

### Events

| Kind | Actions | From |
| --- | --- | --- |
| `release` | `published`, `prereleased` | GitHub, Forgejo, Modrinth |
| `push` | `pushed`, `forced`: the branch's history rewritten | GitHub, Forgejo; Forgejo does not tell a force-push |
| `pull_request` | `opened`, `closed`, `merged`, `reopened`, `approved`, `changes_requested`, `reviewed` | GitHub, Forgejo |
| `issue` | `opened`, `closed`, `reopened` | GitHub, Forgejo |
| `comment` | `issue`, `pull_request`, `commit`, `discussion`: what was commented on | GitHub, Forgejo |
| `discussion` | `created`, `answered` | GitHub |
| `star`, `fork` | | GitHub; Forgejo sends forks |
| `watch` | | none yet; GitHub's watch event is a star, so it is not posted twice |
| `workflow_failed` | | GitHub, Forgejo |
| `entry` | | news feeds |

A push is one post however many commits it has, listing the first five. A force-push is posted even when it brings no new commits. A Modrinth version of the type `release` is `published`; a beta or alpha is `prereleased`.

### Conditions

`when` takes the conditions of [Permissions](../permissions/index.md) that are about an event, and `any`, `all` and `not` around them:

| Condition | Holds for an event |
| --- | --- |
| `feeds:source: [github, forgejo]` | from one of the sources: `github`, `forgejo`, `modrinth`, `rss` |
| `feeds:project: ["whereareiam/*"]` | of a project: a repository's full name, a Modrinth project's slug, a news feed's name |
| `feeds:visibility: public` | of a `public` or a `private` project; Forgejo's internal repositories are private |
| `feeds:sender: [asuna]` | by someone, by their name at the service |

Names match in any case, and `*` stands for any characters.

### Digests

A route with `digest` gathers the stars, forks and watches it takes and posts them together once the time has passed since the first: one embed for each project, with a line for each kind, how many and the first five names. Other events of the route are posted as they come. What a digest gathered survives a restart; a digest of a route removed in the meantime is dropped.

## What posts look like

An `embed` post looks like GitHub's own posts in Discord, whatever service it comes from. It is headed by who did it, with their picture, linking their profile; titled by a short phrase of what happened that links it; and signed with the project's full name and the subject's labels, such as `whereareiam/forgejo-github-theme · bug, forms`:

| Event | Title |
| --- | --- |
| an issue opened, closed, reopened | `Issue opened: #313 Action summary list can exceed page length` |
| a pull request opened, closed, reopened, merged | `Pull request merged: #331 Add feeds`; `Pull request merged into release/1.x: #331 …` when it went into another branch than the default one |
| a review | `Pull request approved: #43 …`, `Changes requested on pull request #43 …`, `New review on pull request #43 …` |
| a comment | `New comment on pull request #43: …`, `New comment on issue #12: …`, ``New comment on commit `abc1234` `` |
| a discussion | `New discussion: #12 …`, `Discussion answered: #12 …` |
| a star, a fork, a watch | `[whereareiam/Yui] New star added`, `[whereareiam/Yui] Fork created: asuna/Yui`, `[whereareiam/Yui] New watcher added`; a star and a watch link the repository, a fork the fork, and they have no footer, since their title names the repository |
| a push | `[Yui:dev] 3 new commits`, the repository's own name and the branch; it has no footer, since its title names the repository |
| a force-push | ``Branch fix/x was force-pushed to `dee4b4d` `` |
| a release | `New release: v1.2.3`, `New pre-release: v1.3.0-beta.1` |
| a failed workflow | `Workflow failed: Build`, and the branch it ran on |
| a news feed's entry | its headline |

A push lists its commits, a line each: ``[`6936524`](link) first line of the message - author``, the line cut at 50 characters as GitHub cuts it. Below an issue, a pull request, a comment, a discussion, a review or a release, the post shows a plain excerpt of what it says, about 200 characters cut at a word: HTML, images and Markdown's marks are dropped, blank lines too, and headings become `Heading: value` pairs, so that an issue form reads `Theme version: 1.8.0 · Forgejo version: 17.0.1`; a field answered *No response* is left out.

The colours are GitHub's own: an opened issue `#EB6420`, an opened pull request `#38C172`, a merged one `#6F42C1`, a closed issue or pull request `#000000`, a comment `#C0E5A3`, a push `#7289DA` and a force-push `#E03C31`; a release is green `#3FB950` and a failed workflow red `#F85149`. Every other post, a star, a fork or a watch among them, and a digest have no colour, and Discord draws its grey. The titles are the texts of `plugins/feeds/messages/<locale>/posts.yml` and `digests.yml`, in `settings.yml`'s `locale`, since everyone in a channel reads them.

### Shaping posts

Every post is an embed of [`style/embeds.yml`](../configuration/index.md#style). Feeds ships its own, `feeds:<kind>` and `feeds:<kind>.<action>` (`feeds:issue`, `feeds:issue.closed`, `feeds:star`), which `feeds:event` underlies: the sender above, the link, the project and labels below. An event takes the one of its kind and action when there is one, else the one of its kind; a digest takes `feeds:digest`. Change one in `style/embeds.yml` and every route posts it so:

```yaml
# style/embeds.yml
"feeds:star":
  color: "#FFD33D"
"feeds:event":
  footer: { text: "{project}" }   # no labels below any post
```

A route gives an event an embed of its own with a map: an embed's name, one written in place that takes what it leaves unset from the embed its `extends` names, or `~` for Feeds' own. The other routes keep theirs:

```yaml
# plugins/feeds/routes/development.yml
development:
  events:
    push: ~
    pull_request: ~
    issue.closed: { extends: "feeds:issue.closed", description: "Closed by {sender}" }
    release: my-release            # an embed of style/embeds.yml
  channel: development
```

An event's embed inserts these values; one an event does not have is empty:

| Value | Is |
| --- | --- |
| `{sender}`, `{sender.url}`, `{sender.avatar}` | who did it, their profile and picture |
| `{project}`, `{project.name}`, `{project.url}`, `{project.homepage}` | the project's full name (`whereareiam/Yui`), its own name (`Yui`), its page and website |
| `{title}`, `{reference}`, `{subject}`, `{url}` | the subject's title, how the service refers to it (`#42`, `v1.2.0`), both together or else the project's name, and its link |
| `{excerpt}` | a plain excerpt of what the subject says, as above |
| `{labels}`, `{labels.count}` | its labels, joined with `, `, and how many |
| `{branch}`, `{base}`, `{base.default}`, `{head}` | the branch pushed to or of a pull request, the branch a pull request merges into and whether it is the default one (`true`, `false`), the commit a push leaves the branch at |
| `{commits}`, `{commits.count}` | a push's commit lines, as above, and how many commits it has |
| `{previous}`, `{changes}` | the release before a release, and the link of the changes since |
| `{source}`, `{source.name}`, `{kind}`, `{action}` | the service's key and name, the event's kind and action |
| `{github.…}`, `{forgejo.…}`, `{modrinth.…}`, `{rss.…}` | anything the service sent, by its path: `{github.issue.milestone.title}`, `{modrinth.loaders}`; a list is joined with `, ` |

A digest's embed inserts `{project}`, `{project.url}`, `{count}` and `{lines}`. A route whose embed inserts a value no event has, such as `{milestone}`, stops Feeds from starting. A service's own value is only there for its events: `{github.issue.milestone.title}` is empty for a Forgejo issue.

### Posting as the service

A route with `as: service` posts each event under the name and logo of the service it comes from, such as GitHub, instead of Yui's. Yui posts through a webhook of its own in the channel, named `Feeds`, which it makes the first time and makes again when someone deletes it. It needs the permission to manage the channel's webhooks: give Yui's role *Manage Webhooks*, on the server or in the channel. Without it, the post is lost and the log says why. A digest sums up what Yui counted, so Yui posts it either way. A news feed's entries are posted under the feed's name; Forgejo and news feeds have no logo, so they show the webhook's own picture.

### Announcements

A route with `look: announcement` posts a release the way you would announce it yourself, as a message:

```text
# Update 3.0.1 - Fixes for Logins, Clusters and SQLite

Identica 3.0.1 fixes players left without a prompt or reason on the auth server, …

@Identica
[Download]  [Changes since 3.0.0]  [Release notes]
```

- The heading is the release notes' own when they open with one (`# …`); otherwise it is the project's name and the release, as `announcement` in `posts.yml` writes it.
- Below it is the notes' first paragraph, shortened to 1500 characters. HTML comments in the notes are left out.
- **Download** links the repository's website, as GitHub or Forgejo know it; without one there is no such button.
- **Changes since** compares the release with the one before it, which Yui asks GitHub or Forgejo for: for a release the last release before it, pre-releases left out, and for a pre-release the last one of either kind. Only a public repository is asked, without a token; when there is no release before it, or the service cannot be asked, there is no such button and the log says why.
- **Release notes** links the release, where its full notes and files are.

## Receiving webhooks

GitHub and Forgejo send their events to Yui's web endpoint, which is off until `settings.yml` names a port:

```yaml
# settings.yml
web:
  port: 8080
```

Yui then takes webhooks at `http://<host>:8080/webhooks/<server>/feeds-github` and `/webhooks/<server>/feeds-forgejo`, where `<server>` is the server's name in `servers` of `settings.yml`, or its id. Put it behind your reverse proxy or ingress with HTTPS and make only `/webhooks/` public; see [Configuration](../configuration/index.md#settingsyml).

### GitHub

One GitHub App installed on your repositories sends every event, so there is nothing to set up per repository:

1. Create the App under your account's or organisation's **Settings > Developer settings > GitHub Apps > New GitHub App**.
2. Set **Webhook URL** to `https://<your host>/webhooks/<server>/feeds-github` and **Webhook secret** to a long random text.
3. Give it read-only **Repository permissions**: Metadata, Contents, Issues, Pull requests, Discussions and Actions.
4. Under **Subscribe to events**, tick Release, Push, Pull request, Pull request review, Pull request review comment, Issues, Issue comment, Discussion, Discussion comment, Commit comment, Star, Fork and Workflow run.
5. Create it, then **Install App** on all repositories or the ones Feeds should post.

Give Yui the secret, from the environment rather than the file:

```yaml
# plugins/feeds-github/settings.yml
secret: "${GITHUB_WEBHOOK_SECRET}"
```

A request not signed with the secret is refused with `401`, and so is every request while no secret is set.

### Forgejo

Add a webhook of the type Forgejo to a repository, or to an organisation for all its repositories, under **Settings > Webhooks**: the target URL `https://<your host>/webhooks/<server>/feeds-forgejo`, the content type `application/json`, a secret, and the events releases, push, fork, issues, issue comments, pull requests, pull request reviews and action run failures. Then:

```yaml
# plugins/feeds-forgejo/settings.yml
secret: "${FORGEJO_WEBHOOK_SECRET}"
```

### Modrinth

```yaml
# plugins/feeds-modrinth/settings.yml
projects: [yui, templify]
every: 30m
```

`projects` are slugs or ids. The first look at a project posts nothing and remembers its versions; each later look posts the versions it had not seen, the oldest first.

### News feeds

```yaml
# plugins/feeds-rss/settings.yml
feeds:
  minecraft: "https://www.minecraft.net/en-us/feeds/community-content/rss"
every: 30m
```

Each feed has a name of yours, which `feeds:project` matches. RSS 2.0, RSS 1.0 and Atom are read; like Modrinth, the first look posts nothing, and later ones post the new entries as plain text.
