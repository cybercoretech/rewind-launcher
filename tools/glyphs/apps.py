#!/usr/bin/env python3
"""Rewind's app list: glyph -> well-known packages. Writes feature/theme/src/main/res/xml/rewind_appfilter.xml.

A generic list of public apps, sorted by what they do; it says nothing about which apps anyone has installed. Entries
match by package (the class is a placeholder, so the same-package fallback picks them up). Each package has one glyph.

    python3 tools/glyphs/apps.py
"""
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "feature/theme/src/main/res/xml/rewind_appfilter.xml")

# Exact components kept from the first list (Samsung and system apps whose launcher class is known).
EXACT = [
    ("com.android.vending/com.android.vending.AssetBrowserActivity", "store"),
    ("com.sec.android.app.samsungapps/.SamsungAppsMainActivity", "store"),
    ("com.sec.android.app.popupcalculator/.Calculator", "calculator"),
    ("com.google.android.calculator/com.android.calculator2.Calculator", "calculator"),
    ("com.samsung.android.app.notes/.memolist.MemoListActivity", "notes"),
    ("com.sec.android.app.voicenote/.main.VNMainActivity", "recorder"),
    ("com.samsung.android.spay/.common.SpayLauncherActivity", "wallet"),
    ("com.sec.android.app.shealth/.home.HomeActivity", "health"),
    ("com.samsung.android.oneconnect/.ui.SCMainActivity", "devices"),
    ("com.android.settings/com.android.settings.Settings", "settings"),
]

APPS = {
    "phone": "com.google.android.dialer com.samsung.android.dialer com.android.dialer com.google.android.apps.googlevoice "
             "com.truecaller com.textnow",
    "messages": "com.google.android.apps.messaging com.samsung.android.messaging com.android.mms com.whatsapp com.facebook.orca "
                "org.telegram.messenger com.viber.voip jp.naver.line.android com.kakao.talk com.tencent.mm com.textra",
    "private_chat": "org.thoughtcrime.securesms network.loki.messenger im.vector.app ch.threema.app com.wire chat.simplex.app "
                    "org.briarproject.briar.android",
    "contacts": "com.samsung.android.app.contacts com.google.android.contacts com.android.contacts",
    "mail": "com.google.android.gm com.google.android.gm.lite ch.protonmail.android com.microsoft.office.outlook "
            "com.yahoo.mobile.client.android.mail com.samsung.android.email.provider me.bluemail.mail com.fsck.k9 "
            "com.fastmail.app com.readdle.spark eu.faircode.email de.tutao.tutanota",
    "forum": "com.reddit.frontpage com.discord com.quora.android com.nextdoor com.Slack com.jerboa "
             "ml.docilealligator.infinityforreddit com.laurencedawson.reddit_sync",
    "social": "com.facebook.katana com.facebook.lite com.instagram.android com.instagram.barcelona com.twitter.android "
              "com.snapchat.android com.pinterest com.linkedin.android com.tumblr org.joinmastodon.android xyz.blueskyweb.app",
    "news": "com.google.android.apps.magazines flipboard.app com.microsoft.amp.apps.bingnews com.cnn.mobile.android.phone "
            "bbc.mobile.news.ww com.nytimes.android com.samsung.android.app.spage com.particlenews.newsbreak com.guardian "
            "com.foxnews.android com.washingtonpost.android com.devhd.feedly com.innologica.inoreader",
    "voicemail": "com.samsung.vvm com.att.mobile.android.vvm com.tmobile.vvm.application",
    "ai": "com.anthropic.claude com.openai.chatgpt com.google.android.apps.bard ai.x.grok com.microsoft.copilot "
          "ai.perplexity.app.android com.samsung.android.bixby.agent com.deepseek.chat com.amazon.dee.app "
          "com.google.android.apps.googleassistant",
    "search": "com.google.android.googlequicksearchbox com.microsoft.bing com.google.android.apps.searchlite",
    "translate": "com.google.android.apps.translate com.microsoft.translator com.deepl.mobiletranslator com.naver.labs.translator",
    "scan": "com.google.ar.lens com.gamma.scan com.simplescan.scanner com.adobe.scan.android com.microsoft.office.officelens "
            "com.intsig.camscanner com.google.zxing.client.android com.teacapps.barcodescanner",
    "document": "com.google.android.apps.docs.editors.docs com.microsoft.office.word com.microsoft.office.officehubrow "
                "com.nexxlabs.mdreader cn.wps.moffice_eng",
    "spreadsheet": "com.google.android.apps.docs.editors.sheets com.microsoft.office.excel",
    "slides": "com.google.android.apps.docs.editors.slides com.microsoft.office.powerpoint",
    "pdf": "com.adobe.reader pdf.reader.pdfviewer.pdfeditor com.xodo.pdf.reader com.foxit.mobile.pdf.lite "
           "com.google.android.apps.pdfviewer com.artifex.mupdf.viewer.app",
    "editor": "com.rhmsoft.edit.pro com.rhmsoft.edit net.gsantner.markor",
    "notes": "com.google.android.keep com.simplemobiletools.notes com.simplemobiletools.notes.pro com.microsoft.office.onenote "
             "com.evernote so.notion.id md.obsidian com.automattic.simplenote org.fossify.notes com.standardnotes net.cozic.joplin",
    "tasks": "com.microsoft.planner com.microsoft.todos com.todoist com.google.android.apps.tasks com.ticktick.task com.anydo "
             "com.trello com.asana.app com.monday.monday org.tasks",
    "cloud": "com.google.android.apps.docs com.dropbox.android com.microsoft.skydrive me.proton.android.drive "
             "mega.privacy.android.app com.pcloud.pcloud com.att.personalcloud com.google.android.apps.subscriptions.red "
             "com.box.android com.nextcloud.client com.owncloud.android com.sync.mobileapp",
    "vpn": "ch.protonvpn.android com.tailscale.ipn io.github.bropines.tailscaled org.torproject.android com.evozi.injector "
           "com.wireguard.android net.openvpn.openvpn de.blinkt.openvpn com.nordvpn.android com.expressvpn.vpn "
           "com.cloudflare.onedotonedotonedotone net.mullvad.mullvadvpn com.surfshark.vpnclient.android "
           "free.vpn.unblock.proxy.turbovpn com.privateinternetaccess.android com.windscribe.vpn",
    "security": "com.att.mobilesecurity dev.cybercore.signalwarden dev.cybercore.cybermeta com.avast.android.mobilesecurity "
                "com.bitdefender.security com.lookout com.wsandroid.suite com.kms.free org.malwarebytes.antimalware",
    "passwords": "com.x8bit.bitwarden proton.android.pass com.samsung.android.samsungpass dev.cybercore.cybervault "
                 "com.agilebits.onepassword com.lastpass.lpandroid com.dashlane keepass2android.keepass2android "
                 "com.kunzisoft.keepass.free com.callpod.android_apps.keeper io.enpass.app",
    "authenticator": "com.azure.authenticator com.google.android.apps.authenticator2 proton.android.authenticator "
                     "dev.cybercore.cyberauth com.authy.authy com.beemdevelopment.aegis com.duosecurity.duomobile "
                     "org.fedorahosted.freeotp com.yubico.yubioath com.lastpass.authenticator com.twofasapp",
    "terminal": "com.termux org.connectbot com.server.auditor.ssh.client dev.cybercore.cyberterm tech.ula "
                "com.inspiredandroid.linuxcommandbibliotheca com.churan.shizako moe.shizuku.privileged.api com.sonelli.juicessh "
                "jackpal.androidterm",
    "code": "com.github.android com.amazon.aws.builder com.foxdebug.acodeapp com.aide.ui com.manichord.mgit",
    "server": "com.aws.android dev.cybercore.nightwatch com.uptimerobot com.google.android.apps.cloudconsole",
    "network": "com.overlook.android.fing net.techet.netanalyzer.an com.appplanex.dnschanger org.adaway",
    "wifi": "abdelrahman.wifianalyzerpro com.ubnt.usurvey com.tplink.tether com.vrem.wifianalyzer com.farproc.wifi.analyzer "
            "com.netgear.netgearup com.eero.android",
    "speed": "org.zwanoo.android.speedtest com.netflix.Speedtest",
    "battery": "com.digibites.accubattery",
    "device_info": "com.ytheekshana.deviceinfo flar2.devcheck com.cpuid.cpu_z com.finalwire.aida64 com.antutu.ABenchMark",
    "keyboard": "com.google.android.inputmethod.latin com.touchtype.swiftkey com.samsung.android.honeyboard "
                "dev.patrickgold.florisboard helium314.keyboard com.syntellia.fleksy.keyboard org.futo.inputmethod.latin",
    "automation": "com.arlosoft.macrodroid com.llamalab.automate com.joaomgcd.autotools com.joaomgcd.autoinput "
                  "com.joaomgcd.autocontacts com.joaomgcd.autovoice com.joaomgcd.autonotification net.dinglisch.android.taskerm "
                  "com.ifttt.ifttt",
    "notifications": "io.heckel.ntfy com.pushbullet.android net.pushover.client",
    "video": "com.google.android.youtube com.google.android.apps.youtube.kids com.mxtech.videoplayer.ad "
             "com.mxtech.videoplayer.pro com.google.android.apps.youtube.producer org.videolan.vlc com.vimeo.android.videoapp "
             "tv.twitch.android.app com.zhiliaoapp.musically org.schabi.newpipe is.xyz.mpv com.brouken.player",
    "tv": "com.samsung.android.tvplus tv.pluto.android com.tubitv com.peacocktv.peacockandroid com.google.android.videos "
          "com.sling com.hulu.plus com.roku.remote",
    "movies": "com.netflix.mediaclient com.amazon.avod.thirdpartyclient com.disney.disneyplus com.wbd.stream com.imdb.mobile "
              "com.future.moviesByFawesomeAndroidTV com.cbs.app com.crunchyroll.crunchyroid com.fandango com.plexapp.android",
    "video_call": "com.google.android.apps.tachyon us.zoom.videomeetings com.microsoft.teams com.skype.raider "
                  "com.cisco.webex.meetings com.google.android.apps.meetings org.jitsi.meet",
    "radio": "com.pandora.android com.clearchannel.iheartradio.controller tunein.player com.sirius org.y20k.transistor",
    "music": "com.spotify.music com.amazon.mp3 com.google.android.apps.youtube.music com.soundcloud.android deezer.android.app "
             "com.aspiro.tidal com.apple.android.music com.shazam.android com.maxmpz.audioplayer in.krosbits.musicolet "
             "com.bandcamp.android com.sec.android.app.music",
    "headphones": "com.woertec.tozo com.sony.songpal.mdr com.bose.bosemusic",
    "sound": "com.ktwapps.soundmeter",
    "recorder": "com.digipom.easyvoicerecorder.pro com.digipom.easyvoicerecorder com.simplemobiletools.voicerecorder "
                "com.google.android.apps.recorder org.fossify.voicerecorder",
    "shopping": "com.amazon.mShop.android.shopping com.walmart.android com.safeway.client.android.safeway com.target.ui "
                "com.ebay.mobile com.contextlogic.wish com.einnovation.temu com.alibaba.aliexpresshd com.etsy.android "
                "com.bestbuy.android com.kroger.mobile com.lowes.android com.zzkko",
    "food": "com.mcdonalds.app com.chickfila.cfaflagship com.dominospizza com.yelp.android com.opentable",
    "delivery": "com.doordash.driverapp com.dd.doordash com.ubercab.eats com.grubhub.android com.instacart.client "
                "com.instacart.shopper com.ups.mobile.android com.fedex.ida.android com.amazon.flex.rabbit",
    "bank": "com.discoverfinancial.mobile com.chase.sig.android com.wf.wellsfargomobile com.infonow.bofa com.konylabs.capitalone "
            "com.usaa.mobile.android.usaa com.citi.citimobile com.ally.MobileBanking com.sofi.mobile com.onedebit.chime com.td "
            "com.usbank.mobilebanking com.pnc.ecommerce.mobile com.navyfederal.android com.revolut.revolut",
    "money": "com.paypal.android.p2pmobile com.squareup.cash com.venmo com.zellepay.zelle com.google.android.apps.paidtasks "
             "com.transferwise.android com.westernunion.android.mtapp com.youneedabudget.evergreen.app",
    "card": "com.propel.ebenefits com.americanexpress.android.acctsvcs.us",
    "wallet": "com.google.android.apps.walletnfcrel",
    "charts": "com.stripe.android.dashboard com.robinhood.android com.coinbase.android com.schwab.mobile com.fidelity.android "
              "com.etrade.mobilepro.activity org.dayup.stocks com.yahoo.mobile.client.android.finance "
              "com.tradingview.tradingviewapp com.google.android.apps.giant com.creditkarma.mobile",
    "coffee": "app.buymeacoffee com.starbucks.mobilecard com.dunkinbrands.otgo",
    "utility": "com.portlandgeneral.csapp",
    "carrier": "com.att.myWireless com.att.dh com.ziplyfiber.myziply2 com.tmobile.pr.mytmobile com.vzw.hss.myverizon "
               "com.metropcs.metrozone com.cricketwireless.mycricket com.google.android.apps.tycho",
    "id": "gov.or.oregonone",
    "heart": "com.samsung.sree",
    "launcher": "appmania.launcher.opus com.simplemobiletools.launcher net.cybercoretech.rewind net.cybercoretech.rewind.debug "
                "com.teslacoilsw.launcher com.microsoft.launcher bitpit.launcher app.lawnchair com.sec.android.app.launcher "
                "com.actionlauncher.playstore ginlemon.flowerfree app.olauncher com.jkuester.unlauncher",
    "theme": "net.zedge.android com.samsung.android.goodlock theme.drumdestroyer.emperial.launcher com.samsung.android.themestore "
             "org.kustom.wallpaper org.kustom.widget com.backdrops.wallpapers com.google.android.apps.wallpaper "
             "app.moertel.retro.iconpack.neon atomic.black.icon.pack best.black.icons.ddt black.nougat.icons.ddt "
             "black.pixel.icons.ddt com.creativepixels.camodark.iconpack.app com.spaceman.verticonspro ddt.dominion.icon.pack "
             "ddt.ultra.icon.pack kraken.unleashed.icons.ddt perfect.icon.pack.ddt supreme.icon.pack.ddt vintage.icon.pack.ddt",
    "games": "com.samsung.android.game.gamehome com.google.android.play.games com.supercell.clashofclans com.king.candycrushsaga "
             "com.mojang.minecraftpe com.roblox.client com.chess com.nianticlabs.pokemongo com.innersloth.spacemafia "
             "com.kiloo.subwaysurf com.activision.callofduty.shooter com.valvesoftware.android.steam.community com.retroarch "
             "org.dolphinemu.dolphinemu",
    "help": "com.samsung.android.app.tips com.samsung.android.voc",
    "find": "com.samsung.android.app.find com.google.android.apps.adm com.life360.android.safetymapd com.thetileapp.tile",
    "transfer": "com.sec.android.easyMover com.riteshsahu.SMSBackupRestorePro com.riteshsahu.SMSBackupRestore "
                "org.localsend.localsend_app com.nutomic.syncthingandroid com.github.catfriend1.syncthingandroid "
                "com.lenovo.anyshare.gps",
    "downloads": "org.freedownloadmanager.fdm com.dv.adm idm.internet.download.manager com.utorrent.client "
                 "org.proninyaroslav.libretorrent com.frostwire.android com.android.providers.downloads.ui",
    "private_browser": "com.androidbull.incognito.browser org.mozilla.focus org.mozilla.klar org.torproject.torbrowser "
                       "com.duckduckgo.mobile.android",
    "browser": "com.brave.browser com.brave.browser_beta com.brave.browser_nightly com.android.chrome com.chrome.beta "
               "com.chrome.dev com.chrome.canary com.opera.browser com.opera.mini.native com.opera.gx org.mozilla.firefox "
               "org.mozilla.firefox_beta org.mozilla.fenix com.sec.android.app.sbrowser com.microsoft.emmx com.vivaldi.browser "
               "com.kiwibrowser.browser com.ecosia.android org.bromite.bromite com.UCMobile.intl mark.via.gp",
    "drawing": "com.samsung.android.app.sketchbook com.adsk.sketchbook com.canva.editor jp.ne.ibis.ibispaintx.app "
               "com.medibang.android.paint.tablet org.krita",
    "adjust": "com.niksoftware.snapseed com.frack.xeq com.psoffritti.jpgconverter com.adobe.lrmobile com.picsart.studio "
              "com.vsco.cam com.adobe.psmobile com.cyberlink.powerdirector.DRA140225_01 com.camerasideas.instashot "
              "com.nexstreaming.app.kinemasterfree com.pittvandewitt.wavelet",
    "weather": "com.weather.Weather com.accuweather.android com.sec.android.daemonapp com.handmark.expressweather "
               "com.wunderground.android.weather org.breezyweather com.windyty.android com.droid27.transparentclockweather "
               "com.yahoo.mobile.client.android.weather",
    "books": "com.amazon.kindle com.google.android.apps.books com.audible.application org.readera com.goodreads "
             "com.overdrive.mobile.android.libby com.scribd.app.reader0 wp.wattpad org.koreader.launcher "
             "com.faultexception.reader com.storytel",
    "travel": "com.airbnb.android com.booking com.expedia.bookings com.tripadvisor.tripadvisor com.kayak.android "
              "com.delta.mobile.android com.aa.android com.united.mobile.android com.southwestairlines.mobile "
              "com.hopper.mountainview.play",
    "car": "com.ubercab com.lyft.android com.ubercab.driver com.google.android.projection.gearhead com.teslamotors.tesla "
           "gbis.gbandroid com.turo com.spothero.spothero",
    "maps": "com.google.android.apps.maps com.waze net.osmand net.osmand.plus app.organicmaps com.here.app.maps "
            "com.citymapper.app.release com.google.earth",
    "learning": "com.duolingo org.khanacademy.android com.coursera.android com.udemy.android com.quizlet.quizletandroid "
                "com.ichi2.anki com.google.android.apps.classroom com.babbel.mobile.android.en com.microblink.photomath",
    "health": "org.kp.m com.google.android.apps.fitness com.fitbit.FitbitMobile com.myfitnesspal.android com.strava "
              "com.calm.android com.getsomeheadspace.android com.garmin.android.apps.connectmobile com.ouraring.oura "
              "org.iggymedia.periodtracker com.cvs.launchers.cvs com.goodrx epic.mychart.android",
    "devices": "com.google.android.apps.chromecast.app io.homeassistant.companion.android com.philips.lighting.hue2 "
               "com.ringapp com.tuya.smartlife com.tplink.kasa_android com.samsung.android.app.watchmanager",
    "camera": "com.sec.android.app.camera app.grapheneos.camera.play com.simplemobiletools.camera com.google.android.GoogleCamera "
              "org.lineageos.aperture net.sourceforge.opencamera",
    "gallery": "com.google.android.apps.photos com.google.android.apps.photosgo com.sec.android.gallery3d "
               "com.amazon.clouddrive.photos dev.cybercore.holodrive.photos com.simplemobiletools.gallery.pro "
               "org.fossify.gallery com.yahoo.mobile.client.android.flickr app.immich",
    "files": "com.google.android.apps.nbu.files com.sec.android.app.myfiles com.simplemobiletools.filemanager "
             "com.simplemobiletools.filemanager.pro pl.solidexplorer2 com.mixplorer com.ghisler.android.TotalCommander "
             "com.lonelycatgames.Xplore me.zhanghai.android.files org.fossify.filemanager",
    "calendar": "com.google.android.calendar com.samsung.android.calendar com.appgenix.bizcal org.withouthat.acalendar ws.xsoh.etar",
    "clock": "com.google.android.deskclock com.sec.android.app.clockpackage com.simplemobiletools.clock org.fossify.clock "
             "com.urbandroid.sleep droom.sleepIfUCan",
    "calculator": "com.simplemobiletools.calculator org.fossify.calculator com.android.calculator2",
    "store": "com.looker.droidify com.machiav3lli.fdroid org.fdroid.fdroid com.aurora.store com.amazon.venezia "
             "dev.imranr.obtainium com.apkpure.aegon",
}


def build():
    seen = {}
    for comp, glyph in EXACT:
        seen.setdefault(comp.split("/")[0], glyph)
    for glyph, pkgs in APPS.items():
        for pkg in pkgs.split():
            if pkg in seen and seen[pkg] != glyph:
                sys.exit("%s is listed as %s and %s" % (pkg, seen[pkg], glyph))
            seen[pkg] = glyph
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Rewind glyph pack: which glyph an app gets. Same format as an ADW/Nova appfilter; matched by exact component,",
        "     then by package (first entry in file order), then by role and category. Generated by tools/glyphs/apps.py:",
        "     a generic list of public apps by what they do; edit the list there, not this file. -->",
        "<resources>",
    ]
    for comp, glyph in EXACT:
        lines.append('    <item component="ComponentInfo{%s}" drawable="rw_glyph_%s" />' % (comp, glyph))
    exact_pkgs = {c.split("/")[0] for c, _ in EXACT}
    for glyph, pkgs in APPS.items():
        entries = [p for p in dict.fromkeys(pkgs.split()) if p not in exact_pkgs]
        if not entries:
            continue
        lines.append("    <!-- %s -->" % glyph)
        for pkg in entries:
            lines.append('    <item component="ComponentInfo{%s/.Main}" drawable="rw_glyph_%s" />' % (pkg, glyph))
    lines.append("</resources>")
    with open(OUT, "w") as f:
        f.write("\n".join(lines) + "\n")
    print("%d packages, %d glyphs used" % (len(seen), len(set(seen.values()))))


if __name__ == "__main__":
    build()
