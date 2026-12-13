---
title: Feeds
description: Post releases, pull requests, pushes and news from GitHub, Forgejo, Modrinth and news feeds into your channels.
---

Feeds posts what happens elsewhere into your channels: a release on GitHub, a pull request merged on Forgejo, a new version on Modrinth, an article in a news feed. You set it up once, in one file: routes that say which events go to which channel. Where an event comes from is a source, each a plugin of its own beside Feeds:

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

`plugins/feeds/settings.yml` names the routes:

```yaml
# plugins/feeds/settings.yml
ignored-senders: ["dependabot[bot]", "renovate[bot]", "github-actions[bot]"]
routes:
  releases:
    when:
      - feeds:visibility: public
    events: [release]
    channel: announcements
  reviews:
    when:
      - feeds:project: ["whereareiam/*"]
    events: [pull_request.merged, pull_request.changes_requested]
    channel: development
  development:
    events: [push, pull_request, issue, comment, workflow_failed]
    channel: development
  stars:
    events: [star, fork]
    channel: development
    digest: 1d
```

| Setting | Means | Default |
| --- | --- | --- |
| `events` | The events the route takes: a kind, which takes its every action, or `kind.action` for one action. | required |
| `channel` | Where it posts, an [Atlas](../atlas/index.md) name or an id. | required |
| `when` | Conditions about the event, all of which hold for the route to take it. | every event |
| `digest` | For stars, forks and watches: sum them up for this long, then post them at once. | each is posted |
| `ignored-senders` | Whose events are posted nowhere, by their name at the service, in any case. | the three bots above |

Each channel gets an event once: of the routes that post to one channel, the first in the file that takes the event posts it. Above, a merged pull request of `whereareiam/Yui` is posted by `reviews` and not again by `development`; one of another account is posted by `development`. A route that names a channel or a condition that does not exist stops Feeds from starting, and `/yui reload` keeps the routes that ran.

### Events

| Kind | Actions | From |
| --- | --- | --- |
| `release` | `published`, `prereleased` | GitHub, Forgejo, Modrinth |
| `push` | | GitHub, Forgejo |
| `pull_request` | `opened`, `closed`, `merged`, `reopened`, `approved`, `changes_requested`, `reviewed` | GitHub, Forgejo |
| `issue` | `opened`, `closed`, `reopened` | GitHub, Forgejo |
| `comment` | `issue`, `pull_request`, `commit`, `discussion`: what was commented on | GitHub, Forgejo |
| `discussion` | `created`, `answered` | GitHub |
| `star`, `fork` | | GitHub; Forgejo sends forks |
| `watch` | | none yet; GitHub's watch event is a star, so it is not posted twice |
| `workflow_failed` | | GitHub, Forgejo |
| `entry` | | news feeds |

A push is one post however many commits it has, listing the first five. A Modrinth version of the type `release` is `published`; a beta or alpha is `prereleased`.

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

A post is an embed headed by its project and linking it, titled by what happened and linking it, with a few lines of the subject's own words or the commits of a push, and who did it below. Its colour is the [style](../configuration/index.md#style) of its kind: `success` for releases and merged or approved pull requests, `error` for failed workflows, `info` for issues and discussions, `warning` for changes asked for, `secondary` for comments and closed pull requests, `primary` for the rest. The texts are in `plugins/feeds/messages/<locale>/posts.yml` and `digests.yml`, in `settings.yml`'s `locale`, since everyone in a channel reads them.

## Receiving webhooks

GitHub and Forgejo send their events to Yui's web endpoint, which is off until `settings.yml` names a port:

```yaml
# settings.yml
web:
  port: 8080
```

Yui then takes webhooks at `http://<host>:8080/webhooks/feeds-github` and `/webhooks/feeds-forgejo`. Put it behind your reverse proxy or ingress with HTTPS and make only `/webhooks/` public; see [Configuration](../configuration/index.md#settingsyml).

### GitHub

One GitHub App installed on your repositories sends every event, so there is nothing to set up per repository:

1. Create the App under your account's or organisation's **Settings > Developer settings > GitHub Apps > New GitHub App**.
2. Set **Webhook URL** to `https://<your host>/webhooks/feeds-github` and **Webhook secret** to a long random text.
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

Add a webhook of the type Forgejo to a repository, or to an organisation for all its repositories, under **Settings > Webhooks**: the target URL `https://<your host>/webhooks/feeds-forgejo`, the content type `application/json`, a secret, and the events releases, push, fork, issues, issue comments, pull requests, pull request reviews and action run failures. Then:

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
