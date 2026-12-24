---
title: Identica
description: Let members link their Minecraft accounts, confirm logins, block and unblock, and reset their password.
---

Identica connects your Discord server with Minecraft networks that run [Identica](https://github.com/whereareiam/Identica), the login plugin. It needs [Links](../links/index.md), so put both jars into `plugins/`. A member links their Minecraft account once and can then, from Discord:

- see whether the account is online, and kick it;
- have every login wait for their **Yes** in a direct message;
- hear of each login, and say **That wasn't me**, which blocks the account and disconnects whoever is in it;
- block and unblock the account, and reset its password.

Identica alone keeps who is linked and decides what a member may do. Yui stores no links and no passwords: it asks the network each time and shows the answer.

## Connecting a network

The network calls Yui, so Yui needs its [web endpoint](../configuration/index.md#settingsyml) and an address the network reaches it at over HTTPS. The network itself needs no open port. One Discord server can have several networks, each with an id and a key of its own.

1. Make a key for the network, 32 random bytes in base64url without padding:

   ```bash
   openssl rand -base64 32 | tr '+/' '-_' | tr -d '='
   ```

2. Give Yui the key in an environment variable, such as `IDENTICA_LANTERN_KEY`, and add the network to `plugins/identica/settings.yml` under an id, here `lantern`:

   ```yaml
   # plugins/identica/settings.yml
   networks:
     lantern:
       key: "${IDENTICA_LANTERN_KEY}"
       channel: minecraft
   ```

3. Switch on the web endpoint in Yui's `settings.yml`, and put it behind your reverse proxy with HTTPS. Yui may hold a request for 25 seconds before it answers, so the proxy must wait longer than that.

   ```yaml
   # settings.yml
   web:
     port: 8080
   ```

4. In Identica's social addon, set the address `https://<your host>/webhooks/<server>/identica`, the network's id as `network` and the same key. `<server>` is the Discord server's name in `servers` of Yui's `settings.yml`, or its id.
5. Restart Yui, or use `/yui plugin reload identica`.

| Setting | Means | Default |
| --- | --- | --- |
| `networks.<id>` | A network. Its id holds lower-case letters, digits and `-`, 32 at most, and is the same as `network` in Identica's social addon. | none |
| `networks.<id>.key` | The key the network and Yui share. Without it, the network cannot connect. Keep it in an environment variable, not in the file. | none |
| `networks.<id>.channel` | The channel where Yui keeps the message that tells how to link, by [Atlas](../atlas/index.md) name or id. | none |
| `networks.<id>.head` | Where the picture of a player's head comes from, the address of an image; `{name}` and `{id}` stand for the account's name and id. `none` shows no picture. | `https://mc-heads.net/avatar/{name}/96` |

Members read the name the network gives itself, `networkName` in the settings of Identica's social addon. Yui takes it over whenever the network connects and keeps it for while the network is offline. Until the first connection it shows the id.

The default for `head` shows the skin the name has at Mojang. On a network with skins of its own, or where players without a paid account join, that can be someone else's: set the address of your own skin service there, or `none`.

```yaml
# plugins/identica/settings.yml
networks:
  lantern:
    key: "${IDENTICA_LANTERN_KEY}"
    head: "https://skins.example.com/head/{name}.png"
  harbour:
    key: "${IDENTICA_HARBOUR_KEY}"
    head: none
```

The service in `head` learns the names of the players whose accounts are looked at, since Discord fetches the picture there.

A network may run several proxies. Each connects by itself, and Yui asks all of them where a player could be on any.

With [several servers](../servers/index.md), each has its own networks in its own file, and a network connects only to the server in its address.

## The message in the channel

With `channel`, Yui keeps a [panel](../panels/index.md) there with the three steps and two buttons, **Link account** and **My account**. To put the buttons under a panel of your own instead, leave `channel` out and use Identica's actions:

```yaml
# panels/minecraft.yml
minecraft:
  channel: minecraft
  buttons:
    - action: identica:link
      with:
        network: lantern
    - action: identica:account
      style: secondary
      with:
        network: lantern
```

`with.network` may be left out while the server has one network.

## Linking an account

The player types `/link` in the game and gets a code. In Discord they press **Link account** and enter it; the game then shows them the name of the Discord account and asks whether it is theirs. The reply in Discord says how that ended.

## Roles, and asking in onboarding

Identica depends on [Links](../links/index.md), whose condition `links:linked` roles and channels can follow, and whose step asks for the account while members onboard. Both name a network `identica:<id>`:

```yaml
# roles/members.yml
linked:
  when: [ { links:linked: identica:lantern } ]
```

```yaml
# plugins/onboarding/settings.yml
steps:
  - group: accounts
    steps:
      - links: { accounts: [identica:lantern] }
```

Yui asks each network for all links when it connects and once a day, and follows each change in between. A member may have to join your Minecraft server first to get the code. That time counts towards Onboarding's `follow-up.deadline`, which can kick, so give it enough time or leave the step out.

## My account

**My account** shows the account in a reply only the member sees, with what they can do. A member with several accounts picks one first.

| Button | Does |
| --- | --- |
| **Kick** | Ends the session that is online now. |
| **Confirm logins** | Turns on or off that each login waits for the member's **Yes** in Discord. Both are finished in the game, so someone with only the Discord account cannot switch it off. |
| **Login notices** | Turns on or off the direct message about each login. |
| **Reset password** | Shows a code and the command that takes it. The player types `/resetpassword <code> <new password>` when the server asks for the password, or while logged in; while logins are confirmed, it is `/resetpassword <code> <new password> <recovery code>`. |
| **Block** / **Unblock** | Kicks the player and refuses every login until the member unblocks the account. |
| **Unlink** | Takes the Discord account off. While logins are confirmed, that has to be turned off first. |

Before confirmation is turned on, Yui sends the member a direct message. When it does not arrive, confirmation stays off, since the member could never answer. The code for a new password appears only in the private reply, never in a direct message or the log.

## Direct messages about logins

- **Is this you?** asks whether a login is the member's, with its address, the network's name and the time. **Yes** lets it in, **No** refuses it and offers to reset the password and to block the account. The question says so once it was answered in the game or ended without an answer.
- **Login from a new address** stands out; a login from an address the member used before is a single line. Both have the button **That wasn't me**.

The buttons still work after a restart of Yui. When a question reaches nobody, Yui tells the proxy that asked, which tells the player in the game.

## Changing how it looks

The texts are in `plugins/identica/messages/<locale>.yml`, by subject: `link` for the message in the channel, the step in onboarding and linking, `account` for the account, `login` for the direct messages, `network` for what went wrong with a network, and `actions` for the labels of the two actions. English, German and Russian are included, and each member reads their own language.

```yaml
# plugins/identica/messages/en-US.yml
login:
  question:
    title: "Is that you?"
```

The settings say which embed the main messages are drawn with, one of [`style/embeds.yml`](../configuration/index.md#style) by name or [written in place](../configuration/index.md#choosing-a-messages-embed); without them, these are:

```yaml
# plugins/identica/settings.yml
embeds:
  account:
    overview: primary
    blocked: error
    password: warning
  login:
    question: warning
    confirmed: success
    refused: error
```

| Setting | Shows | May insert |
| --- | --- | --- |
| `embeds.account.overview` | the account | `{account}`, `{head}`, `{network}` |
| `embeds.account.blocked` | the account while it is blocked | `{account}`, `{head}`, `{network}` |
| `embeds.account.password` | the code for a new password | `{account}`, `{code}`, `{until}` |
| `embeds.login.question` | whether a login is the member's | `{account}`, `{address}`, `{network}`, `{asked}` |
| `embeds.login.confirmed`, `embeds.login.refused` | what the member answered | `{account}`, `{network}`, `{at}` |

What an embed leaves unset is Identica's own: its texts, the player's head and the fields.

## When it does not connect

- Members read that the network is not connected: no proxy has reached Yui in the last 15 seconds. Check the address, and that the reverse proxy passes `/webhooks/` on.
- Yui's log says `Refused a request` with the reason: an id or key that differs between the two sides, or clocks more than five minutes apart. The network is told only that it was refused.
- Right after a restart of Yui, it refuses requests signed before it started, since it no longer knows which of them came already. A proxy whose clock is behind Yui's connects again once its clock has passed that moment, so keep the clocks in step.
