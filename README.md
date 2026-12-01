
<p align="center">
<img src="https://meteorclient.com/icon.png" alt="meteor-client-logo" width="15%"/>
</p>

<h1 align="center">Meteor</h1>
<p align="center">A Minecraft Fabric Utility Mod for anarchy servers.</p>

<div align="center">
    <a href="https://discord.gg/bBGQZvd"><img src="https://img.shields.io/discord/689197705683140636?logo=discord" alt="Discord"/></a>
    <br>
    <img src="https://img.shields.io/github/last-commit/MeteorDevelopment/meteor-client" alt="GitHub last commit"/>
    <img src="https://img.shields.io/github/commit-activity/w/MeteorDevelopment/meteor-client" alt="GitHub commit activity"/>
    <img src="https://img.shields.io/github/contributors/MeteorDevelopment/meteor-client" alt="GitHub contributors"/>
    <br>
    <img src="https://img.shields.io/github/languages/code-size/MeteorDevelopment/meteor-client" alt="GitHub code size in bytes"/>
    <img src="https://img.shields.io/endpoint?url=https://ghloc.vercel.app/api/MeteorDevelopment/meteor-client/badge?filter=.java$&label=lines%20of%20code&color=blue" alt="GitHub lines of code"/>
</div>

## Privacy fork

This fork starts from Meteor commit `f2fdbcb5bfd02375c11fdb415fb005fd923d0f38`.
Modified by Isaacf03 on 2026-12-01. The upstream GPL-3.0 license and credits remain in place.
It is an independent fork, not an official Meteor release or a malware-free certification.

- Removed the automatic online-player counter requests, including the shutdown request.
- Added accounts remain in memory for the current session. No account cache is written,
  bulk account exports contain no credentials, and individual account serialization omits
  credential fields. Re-add accounts after restarting; your launcher's normal login still works.
- Startup removes the old `meteor-client/accounts.nbt` cache in this instance. This does not
  erase older backups, exported profiles, clipboard history, or copies in other instances.
  Review those separately if you previously saved credentials. Secure erasure is not promised.
- Discord presence is no longer enabled automatically for new installations. An existing
  user's explicit Discord setting is respected; it can be disabled in the module settings.
- Swarm accepts only connections on this computer, with mutual HMAC-SHA256 authentication,
  fresh challenges, constant-time proof checks and handshake read timeouts. Old clients and
  remote addresses are refused. Both instances must have the same randomly generated
  `METEOR_SWARM_SECRET` environment variable (at least 32 random characters) before launch.
  It is never written to Meteor's settings or sent over the socket. Commands stay on loopback;
  this is not an encrypted protocol for remote use. Swarm refuses to start without the secret.
- The Gradle wrapper is checked against Gradle's official checksum; the distribution checksum
  is pinned. This does not audit or freeze every transitive dependency.

Minecraft authentication and requested online features still use the network, including cape
images, profile lookups and GitHub update information. Add-ons run with the game's permissions
and require their own review. This fork does not modify Minecraft's or the launcher's storage.

### Validate the privacy changes

Use JDK 25 and run `./gradlew build`. The `check` task also runs the executable
`swarmSecurityTest` and `accountPrivacyTest` regression tests. Tests use synthetic credentials
and local sockets, with no Minecraft login or public-server connection.
The output JAR is named `meteor-client-privacy-<version>.jar`; use it in place of upstream
Meteor in a separate Minecraft Java/Fabric instance. Do not load both copies together.

## Usage

### Building
- Clone this repository
- Run `./gradlew build`

### Installation
Follow the [guide](https://meteorclient.com/faq/installation) on the wiki.

## Contributions
We will review and help with all reasonable pull requests as long as the guidelines below are met.

- The license header must be applied to all java source code files.
- IDE or system-related files should be added to the `.gitignore`, never committed in pull requests.
- In general, check existing code to make sure your code matches relatively close to the code already in the project.
- Favour readability over compactness.
- If you need help, check out the [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html) for a reference.

## Bugs and Suggestions
Bug reports and suggestions should be made in this repo's [issue tracker](https://github.com/MeteorDevelopment/meteor-client/issues) using the templates provided.  
Please provide as much information as you can to best help us understand your issue and give a better chance of it being resolved.

## Donations
All of our work is completely free and non-profit (donations pay only for hosting costs), therefore we are very grateful for all donations made to support us in running our community.  
Donations can be made via our [website](https://meteorclient.com/donate) and the minimum amount to get donor benefits is €5.  
You will be rewarded with a role on our Discord server and a customisable in-game cape.  
⚠️ _Make sure to create a Meteor account and link your Discord and Minecraft accounts to fully experience your rewards._ ⚠️

## Credits
[Cabaletta](https://github.com/cabaletta) and [WagYourTail](https://github.com/wagyourtail) for [Baritone](https://github.com/cabaletta/baritone)  
The [Fabric Team](https://github.com/FabricMC) for [Fabric](https://github.com/FabricMC/fabric-loader) and [Yarn](https://github.com/FabricMC/yarn)

## Licensing
This project is licensed under the [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.en.html). 

If you use **ANY** code from the source:
- You must disclose the source code of your modified work and the source code you took from this project. This means you are not allowed to use code from this project (even partially) in a closed-source and/or obfuscated application.
- You must state clearly and obviously to all end users that you are using code from this project.
- Your application must also be licensed under the same license.

*If you have any other questions, check our [FAQ](https://meteorclient.com/faq) or ask in our [Discord](https://meteorclient.com/discord) server.*
