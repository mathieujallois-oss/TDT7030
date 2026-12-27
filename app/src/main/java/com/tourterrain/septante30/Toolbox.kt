package com.tourterrain.septante30

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Boîte à outils 70/30 : condensé de la démarche 7030.fr, pensé comme
 * support de formation d'un nouvel utilisateur, à côté du tour de terrain.
 * Contenu paraphrasé à partir de https://7030.fr/ (consulté le 27/12/2026).
 */
object Toolbox {

    private data class Module(val title: String, val body: String)

    // Lecteur du podcast intégré : un seul MediaPlayer pour la boîte à
    // outils, libéré par MainActivity.onDestroy. La position est mémorisée
    // pour reprendre l'écoute là où elle s'était arrêtée.
    private var podcastPlayer: MediaPlayer? = null
    private var podcastPlayButton: Button? = null
    private var podcastSeekBar: SeekBar? = null
    private var podcastTimeLabel: TextView? = null
    private var podcastDragging = false
    private val podcastHandler = Handler(Looper.getMainLooper())
    private val podcastTicker = object : Runnable {
        override fun run() {
            refreshPodcastUi()
            if (podcastPlayer?.isPlaying == true) {
                podcastHandler.postDelayed(this, 500)
            }
        }
    }

    private fun formatPodcastTime(ms: Int): String {
        val totalSeconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    private fun refreshPodcastUi() {
        val player = podcastPlayer ?: return
        try {
            val duration = player.duration.coerceAtLeast(0)
            val position = player.currentPosition.coerceIn(0, duration)
            podcastSeekBar?.setMax(duration)
            if (!podcastDragging) podcastSeekBar?.setProgress(position)
            podcastTimeLabel?.text =
                "${formatPodcastTime(position)} / ${formatPodcastTime(duration)}"
            podcastPlayButton?.text = when {
                player.isPlaying -> "⏸ Pause"
                duration > 0 && position >= duration - 500 -> "↻ Réécouter"
                position > 0 -> "▶ Reprendre"
                else -> "▶ Écouter"
            }
            podcastPlayButton?.contentDescription = when {
                player.isPlaying -> "Mettre le podcast en pause"
                duration > 0 && position >= duration - 500 -> "Réécouter le podcast"
                position > 0 -> "Reprendre le podcast"
                else -> "Écouter le podcast"
            }
        } catch (_: Exception) {
            // Lecteur en état d'erreur : l'interface reste affichée telle quelle.
        }
    }

    fun savePodcastPosition(context: Context) {
        val player = podcastPlayer ?: return
        try {
            val prefs = context.getSharedPreferences("toolbox", Context.MODE_PRIVATE)
            val duration = player.duration
            val position = player.currentPosition
            if (duration > 0 && position >= duration - 1000) {
                prefs.edit().remove("podcast_position_ms").apply()
            } else if (position > 0) {
                prefs.edit().putInt("podcast_position_ms", position).apply()
            }
        } catch (_: Exception) {
            // Position non mémorisée, sans conséquence pour l'écoute.
        }
    }

    fun releasePodcast(context: Context) {
        savePodcastPosition(context)
        podcastHandler.removeCallbacks(podcastTicker)
        try {
            podcastPlayer?.release()
        } catch (_: Exception) {
            // Déjà libéré.
        }
        podcastPlayer = null
        podcastPlayButton = null
        podcastSeekBar = null
        podcastTimeLabel = null
        podcastDragging = false
    }


    private val trainingSteps = listOf(
        "Jour 1 — Lire « L'équilibre 70/30 » et « SMQDDCE » ci-dessous",
        "Jour 1 — Renseigner poste, nom et parcours dans Bilan / Export",
        "Jour 2 — Faire un premier tour de terrain chronométré (bouton ▶)",
        "Jour 2 — Compter en bûchettes : Actions immédiates et Constats",
        "Jour 3 — Relire « Tour de terrain » et « VJOR » avant de partir",
        "Jour 3 — Écrire les commentaires du jour en code couleur",
        "Jour 4 — Lire « Rituels » et « Résolution de problème »",
        "Jour 4 — Repérer les seuils orange et rouge de la semaine",
        "Jour 5 — Lire « Coaching opérationnel » et « Règles cardinales »",
        "Jour 5 — Exporter le bilan de la semaine (PDF, Excel, CSV)",
        "Semaine 2 — Former un collègue en lui montrant cette boîte à outils"
    )

    private val modules = listOf(
        Module(
            "⚖ L'équilibre managérial 70/30",
            "Le cœur de 7030.fr : équilibrer pratiques, postures et indicateurs, " +
                "avec une posture volontairement positive, comme un sportif. " +
                "Cinq équilibres repères :\n\n" +
                "1. Balayer devant sa porte : 70 % de l'attention et des indicateurs sur " +
                "sa propre activité, 30 % aux interfaces.\n" +
                "2. Préférer le pare-brise aux rétroviseurs : 70 % d'indicateurs " +
                "d'activité, 30 % d'indicateurs de résultat.\n" +
                "3. Dire « c'est bien » plutôt que « c'est pas mauvais » : 70 % de propos " +
                "positifs, 30 % orientés améliorations.\n" +
                "4. Arrêter de tout rendre urgent : 70 % des indicateurs dans les seuils " +
                "d'acceptation (vert), 30 % maximum en rouge.\n" +
                "5. Développer la zone de confort jusqu'à en faire une zone de génie (70 %), " +
                "et gommer les faiblesses (30 %), plutôt que de reprocher de ne pas en sortir."
        ),
        Module(
            "🎯 SMQDDCE, l'ordre des priorités",
            "La boussole des indicateurs, dans cet ordre :\n\n" +
                "S — Sécurité d'abord (« Safety first »)\n" +
                "M — Motivation et mobilisation des équipes\n" +
                "Q — Qualité, pour le client interne comme externe\n" +
                "D — Dispositifs et équipements disponibles et fiables\n" +
                "D — Délais, le respect des engagements\n" +
                "C — Coûts contenus, conséquence des progrès précédents\n" +
                "E — Environnement, qui donne son sens à l'ensemble\n\n" +
                "« People first » : la sécurité et la motivation passent avant les coûts. " +
                "La performance durable et le bien-être au travail sont indissociables."
        ),
        Module(
            "🚶 Le tour de terrain (TdT), pas à pas",
            "Pièce centrale du système : rester connecté aux équipes et aux vraies " +
                "réalités du terrain, pas aux interprétations. Tous les niveaux " +
                "hiérarchiques y participent.\n\n" +
                "Avant : préparer son parcours (onglet Bilan), partir à l'heure prévue, " +
                "démarrer le chronomètre ▶ de l'application.\n" +
                "Pendant : observer, dialoguer (dont les dialogues sécurité), encourager, " +
                "renforcer le positif. Compter en bûchettes sur les 40 intitulés : " +
                "« Actions / corrections immédiates » quand on règle sur place, " +
                "« Constats sans action » quand le sujet doit être traité ailleurs.\n" +
                "Seuils : l'orange signale une vigilance, le rouge une escalade. " +
                "Toucher le statut d'une ligne pour le forcer si le terrain dit autre chose.\n" +
                "Après : commentaires du jour en code couleur (vert mémo, jaune à vérifier, " +
                "orange rituel, rouge urgence), puis bilan de semaine exporté en PDF, " +
                "Excel ou CSV.\n\n" +
                "Régularité avant tout : présence quotidienne, au minimum hebdomadaire."
        ),
        Module(
            "🟢🟡🟠🔴 VJOR, responsabiliser et escalader",
            "Vert, Jaune, Orange, Rouge : quatre couleurs, chacune avec un sens, " +
                "pour responsabiliser et protéger les équipes selon des seuils " +
                "d'autonomie définis à l'avance.\n\n" +
                "🟢 Vert : dans les seuils, l'équipe gère en autonomie.\n" +
                "🟡 Jaune : vigilance, on surveille et on prépare.\n" +
                "🟠 Orange : écart confirmé, action et suivi rapproché.\n" +
                "🔴 Rouge : escalade, le niveau supérieur prend le relais.\n\n" +
                "L'escalade structurée évite deux écueils : le micromanagement " +
                "(tout remonte) et l'abandon (rien ne remonte). Dans l'application, " +
                "les seuils orange et rouge de chaque intitulé jouent ce rôle."
        ),
        Module(
            "📅 Les rituels qui font tenir le système",
            "Trois rituels hebdomadaires structurent le management : la planification, " +
                "la communication et le développement des équipes, en tête-à-tête (121) " +
                "ou en coaching.\n\n" +
                "• RPO, rituels de priorisation opérationnels transversaux, quotidiens " +
                "ou hebdomadaires : décider au bon niveau, en bottom-up, sans silos.\n" +
                "• Le créneau 11h-12h, clé pour traiter les problèmes sans attendre de " +
                "trouver un créneau commun plus long que le problème lui-même.\n" +
                "• Time boxing et agenda synchronisé : chaque rituel a son heure, " +
                "et on s'y tient.\n" +
                "• Célébrer les progrès, simplement et sincèrement, sans attendre un budget."
        ),
        Module(
            "🧩 Résolution de problème (PDCA)",
            "Contenir d'abord, solutionner ensuite, en temps réel quand c'est possible, " +
                "sinon en temps différé, par exemple au créneau 11h-12h.\n\n" +
                "Plan : comprendre le problème sur le terrain, formuler une hypothèse " +
                "et un plan d'action.\n" +
                "Do : essayer à petite échelle, sur une zone pilote.\n" +
                "Check : mesurer, comparer à la cible, écouter les équipes.\n" +
                "Act : standardiser ce qui marche, ajuster ce qui ne marche pas, " +
                "puis repartir pour un tour.\n\n" +
                "Stabiliser et standardiser tout ce qui peut l'être : c'est ainsi que " +
                "la variabilité (vert, jaune, orange, rouge) recule durablement."
        ),
        Module(
            "🏅 Coaching opérationnel",
            "Proche du coaching sportif : observer, donner un feedback équilibré, " +
                "faire progresser. À 360°, on peut aussi coacher son chef ou son homologue.\n\n" +
                "1. Tout coaching est planifié, jamais à chaud.\n" +
                "2. Observer sans déranger, en prenant des notes.\n" +
                "3. Débriefer avec un support dédié, en alimentant l'un et l'autre.\n" +
                "4. Débriefing équilibré : 70 % de positif, 30 % de pistes d'amélioration.\n" +
                "5. Remercier : chacun profite de l'échange.\n" +
                "6. Formaliser pour ancrer et planifier les axes de développement.\n" +
                "7. Planifier éventuellement un match retour.\n\n" +
                "Un code de déontologie encadre la pratique : le feedback n'est pas " +
                "un reproche, c'est un cadeau."
        ),
        Module(
            "✅❌ Les règles cardinales",
            "À prôner : les valeurs et la vision ; respect, proximité, écoute, feedback ; " +
                "des objectifs à court, moyen et long terme (penser au PASS) ; l'équilibre " +
                "70/30 ; SMQDDCE comme boussole ; time boxing et agenda synchronisé ; " +
                "des rituels transversaux à tous les niveaux ; présence et régularité ; " +
                "gérer son énergie comme un sportif ; apprendre en jouant ; sagesse et recul ; " +
                "célébrer.\n\n" +
                "À fuir : les organisations sans valeurs saines ; autoritarisme, silos, " +
                "centralisation, individualisme ; l'absence d'objectifs et de jalons ; " +
                "le « tout résultat » et le « tout rendre compte » ; le diktat du court terme ; " +
                "changer sans cesse de priorités ; le management mensuel ; les excès ; " +
                "les jeux infantilisants et le microcynisme ; la précipitation " +
                "(en retard, un réflexe : freiner) ; attendre un budget pour remercier."
        ),
        Module(
            "🛠 Outils Lean et digital, à leur juste place",
            "Trois clés à tenir ensemble : les outils, le système de management et " +
                "les postures de leadership. Des outils exceptionnels ne compensent pas " +
                "un système faible, et déployer des outils sans système crée des frustrations.\n\n" +
                "Outils simples et éprouvés : 5S, standards, leçons en un point (OPL), " +
                "bases de sécurité et de communication, planification, études de poste, " +
                "gestion des flux, kanbans et tickets, FIFO, contrôles qualité, TPM, VSM.\n\n" +
                "Digital : rester pragmatique et épuré, fuir les solutions complexes et " +
                "l'infobésité (« trop d'infos tuent l'info »), un seul clic, des repères " +
                "visuels, maîtriser le réel avant son jumeau numérique, et former les " +
                "utilisateurs, même les digital natives. Cette application suit ces règles : " +
                "le terrain d'abord, le comptage en un toucher."
        ),
        Module(
            "👥 DISC, compétences et organisation",
            "DISC de Marston, quatre préférences comportementales pour fluidifier " +
                "les échanges : 🔴 Dominant, 🟡 Influenceur, 🟢 Support, 🔵 Conformiste. " +
                "Adapter sa communication à son interlocuteur, sans l'enfermer dans une case.\n\n" +
                "Compétences : distinguer métier, organisationnelles et comportementales ; " +
                "matrices ILUO en quatre niveaux (Informé, en apprentissage, habilité " +
                "autonome, capable de former les autres) et parcours adaptés. " +
                "Développer les salariés, même au risque qu'ils partent, plutôt que de " +
                "ne pas les développer et qu'ils restent.\n\n" +
                "OHP, organisation humaine de la performance : clarifier rôles et " +
                "responsabilités (RACI : responsable, décideur, consulté, informé), " +
                "ratios d'encadrement équilibrés, délégation réelle et autonomie des " +
                "équipes, transfert de pouvoirs de la hiérarchie et des fonctions " +
                "vers le terrain."
        ),
        Module(
            "🚀 PASS, Vertical Start-Up et démarche",
            "PASS 7030 : des Percées de 30 % (3 maximum), des Améliorations de 10 % " +
                "maximum, des indicateurs à Stabiliser, et des Sujets à Stopper " +
                "(rituels, mails, reportings devenus inutiles).\n\n" +
                "Vertical Start-Up (VSU) : préparer et lancer activités, projets, " +
                "installations ou nouvelles équipes en structurant la préparation et " +
                "la réactivité, car il est impossible de tout prévoir.\n\n" +
                "Démarche d'accompagnement en 7 étapes : Diag'Action « vis ma vie », " +
                "Form'Action de l'équipe de direction, coachings opérationnels, zones " +
                "pilotes, coaching des pilotes, déploiement, puis bilan mesuré : " +
                "progression, valorisation des équipes, marque employeur, retour sur " +
                "investissement et prochaines améliorations.\n\n" +
                "Résultats rapportés par 7030.fr sur ses accompagnements : sécurité " +
                "renforcée (jusqu'à 2 ans sans accident), autonomie des équipes " +
                "multipliée, défauts qualité divisés, délais et disponibilité des " +
                "installations en forte hausse, écarts environnementaux divisés. " +
                "Le retour sur investissement du transfert est souvent inférieur à 4 mois."
        ),
        Module(
            "📖 Lexique express",
            "121 : rencontre en tête-à-tête, moment essentiel d'échange.\n" +
                "ExOp : excellence opérationnelle, et les équipes qui la déploient.\n" +
                "Form'Action : formation combinée à une application immédiate.\n" +
                "GBS : grand bon sens, revenir à l'essentiel.\n" +
                "ILUO : informé, en apprentissage, habilité autonome, formateur.\n" +
                "OPL : leçon en un point, une bonne pratique en une page visuelle.\n" +
                "PASS : percées, améliorations, stabiliser, stopper.\n" +
                "PDCA : plan, do, check, act.\n" +
                "RACI : responsable, décideur, consulté, informé.\n" +
                "RPO : rituels de priorisation opérationnels.\n" +
                "SMQDDCE : sécurité, motivation, qualité, dispositifs, délais, coûts, environnement.\n" +
                "SMP : système de management de la performance.\n" +
                "TdT : tour de terrain structuré, responsabilisant et stimulant.\n" +
                "TPM : maintenance productive totale des équipements.\n" +
                "VJOR : vert, jaune, orange, rouge, seuils d'autonomie et d'escalade.\n" +
                "VSU : Vertical Start-Up, démarrages rapides."
        ),
        Module(
            "💬 Citations de Cyrille Tichy",
            "« L'homme est bon »\n\n" +
                "« Le propre de l'humain c'est d'être différent de son semblable »\n\n" +
                "« Performance durable et bien-être au travail sont absolument indissociables »\n\n" +
                "« On passe trop de temps à réparer ce qui ne marche plus, " +
                "et pas assez à développer »\n\n" +
                "« Une direction qui n'est pas présente sur son terrain, au côté de ses " +
                "équipes, est une direction vouée à faire vivre d'énormes difficultés »\n\n" +
                "« Équilibrez vos pratiques, postures, indicateurs… en 70/30 »\n\n" +
                "« Prenez soin de vous, de votre sérénité ! »"
        )
    )

    fun build(activity: AppCompatActivity, root: LinearLayout, onOpenTour: () -> Unit) {
        val ctx: Context = activity
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        fun color(res: Int) = ContextCompat.getColor(ctx, res)

        fun text(s: String, size: Float, res: Int, bold: Boolean = false) = TextView(ctx).apply {
            text = s
            textSize = size
            setTextColor(color(res))
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setLineSpacing(0f, 1.18f)
        }

        root.removeAllViews()

        root.addView(text("🧰 Boîte à outils 70/30", 17f, R.color.text_primary, true))
        root.addView(text(
            "Condensé de la démarche 7030.fr, à côté du tour de terrain : " +
                "le support pour former un nouvel utilisateur, module par module. " +
                "Toucher un titre pour déplier ou replier.",
            13f, R.color.text_secondary
        ).apply { setPadding(0, dp(4), 0, dp(10)) })

        val actions = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val btnTour = Button(ctx).apply {
            text = "🚶 Ouvrir le tour du jour"
            isAllCaps = false
            setOnClickListener { onOpenTour() }
        }
        val btnSite = Button(ctx).apply {
            text = "🌐 7030.fr"
            isAllCaps = false
            setOnClickListener {
                try {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://7030.fr/")))
                } catch (_: Exception) {
                    Toast.makeText(ctx, "Aucun navigateur disponible", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val btnShare = Button(ctx).apply {
            text = "↗ Partager"
            isAllCaps = false
            setOnClickListener {
                val summary = buildString {
                    append("Boîte à outils 70/30 — condensé de 7030.fr\n\n")
                    for (m in modules) {
                        append(m.title).append("\n").append(m.body).append("\n\n")
                    }
                    append("Source : https://7030.fr/")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Boîte à outils 70/30")
                    putExtra(Intent.EXTRA_TEXT, summary)
                }
                activity.startActivity(Intent.createChooser(intent, "Partager la boîte à outils 70/30"))
            }
        }
        for (b in listOf(btnTour, btnSite, btnShare)) {
            b.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginEnd = dp(6) }
            actions.addView(b)
        }
        root.addView(actions)

        // Podcast intégré, à écouter à côté de la boîte à outils.
        val podcastPrefs = ctx.getSharedPreferences("toolbox", Context.MODE_PRIVATE)
        if (podcastPlayer == null) {
            podcastPlayer = try {
                MediaPlayer.create(ctx, R.raw.podcast_7030)
            } catch (_: Exception) {
                null
            }
            val savedPosition = podcastPrefs.getInt("podcast_position_ms", 0)
            val created = podcastPlayer
            if (created != null && savedPosition > 0 && savedPosition < created.duration - 1000) {
                try {
                    created.seekTo(savedPosition)
                } catch (_: Exception) {
                    // Reprise impossible : lecture depuis le début.
                }
            }
            podcastPlayer?.setOnCompletionListener {
                podcastPrefs.edit().remove("podcast_position_ms").apply()
                podcastHandler.removeCallbacks(podcastTicker)
                refreshPodcastUi()
            }
            podcastPlayer?.setOnErrorListener { _, _, _ ->
                podcastHandler.removeCallbacks(podcastTicker)
                Toast.makeText(ctx, "Lecture du podcast impossible", Toast.LENGTH_SHORT).show()
                refreshPodcastUi()
                true
            }
        }
        val podcastCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        podcastCard.addView(text("🎧 Podcast — Le 70/30 expliqué simplement", 15f, R.color.text_primary, true))
        podcastCard.addView(text(
            "Épisode de 9 minutes intégré à l'application, sans téléchargement : " +
                "les cinq équilibres, les valeurs de Cyrille Tichy, le tour de terrain, " +
                "les bûchettes, VJOR, les rituels et les premiers gestes. " +
                "La position est mémorisée pour reprendre plus tard.",
            13f, R.color.text_secondary
        ).apply { setPadding(0, dp(4), 0, dp(8)) })
        val podcastControls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val btnPodcast = Button(ctx).apply {
            text = "▶ Écouter"
            isAllCaps = false
            contentDescription = "Écouter le podcast"
            isEnabled = podcastPlayer != null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(10) }
            setOnClickListener {
                val player = podcastPlayer ?: return@setOnClickListener
                try {
                    if (player.isPlaying) {
                        player.pause()
                        savePodcastPosition(ctx)
                        podcastHandler.removeCallbacks(podcastTicker)
                    } else {
                        if (player.duration > 0 && player.currentPosition >= player.duration - 500) {
                            player.seekTo(0)
                        }
                        player.start()
                        podcastHandler.removeCallbacks(podcastTicker)
                        podcastHandler.post(podcastTicker)
                    }
                } catch (_: Exception) {
                    Toast.makeText(ctx, "Lecture du podcast impossible", Toast.LENGTH_SHORT).show()
                }
                refreshPodcastUi()
            }
        }
        val podcastTime = text("0:00 / 9:02", 13f, R.color.text_secondary, true)
        podcastControls.addView(btnPodcast)
        podcastControls.addView(podcastTime)
        podcastCard.addView(podcastControls)
        val podcastSeek = SeekBar(ctx).apply {
            contentDescription = "Progression du podcast"
            isEnabled = podcastPlayer != null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val duration = podcastPlayer?.duration?.coerceAtLeast(0) ?: 0
                        podcastTimeLabel?.text =
                            "${formatPodcastTime(value)} / ${formatPodcastTime(duration)}"
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {
                    podcastDragging = true
                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    podcastDragging = false
                    val player = podcastPlayer ?: return
                    try {
                        player.seekTo(seekBar?.progress ?: 0)
                        savePodcastPosition(ctx)
                    } catch (_: Exception) {
                        Toast.makeText(ctx, "Déplacement dans le podcast impossible", Toast.LENGTH_SHORT).show()
                    }
                    refreshPodcastUi()
                    if (player.isPlaying) {
                        podcastHandler.removeCallbacks(podcastTicker)
                        podcastHandler.post(podcastTicker)
                    }
                }
            })
        }
        podcastCard.addView(podcastSeek)
        if (podcastPlayer == null) {
            podcastCard.addView(text(
                "Podcast indisponible sur cet appareil.",
                13f, R.color.text_secondary
            ).apply { setPadding(0, dp(6), 0, 0) })
        }
        podcastPlayButton = btnPodcast
        podcastSeekBar = podcastSeek
        podcastTimeLabel = podcastTime
        root.addView(podcastCard)
        refreshPodcastUi()
        if (podcastPlayer?.isPlaying == true) {
            podcastHandler.removeCallbacks(podcastTicker)
            podcastHandler.post(podcastTicker)
        }


        // Parcours de formation du nouvel utilisateur, coché et mémorisé.
        val prefs = ctx.getSharedPreferences("toolbox", Context.MODE_PRIVATE)
        root.addView(text("🎓 Parcours nouvel utilisateur", 15f, R.color.text_primary, true)
            .apply { setPadding(0, dp(14), 0, dp(2)) })
        val progress = text("", 12.5f, R.color.text_secondary)
        root.addView(progress)
        fun refreshProgress() {
            val done = trainingSteps.indices.count { prefs.getBoolean("step_$it", false) }
            progress.text = "Progression : $done / ${trainingSteps.size}" +
                if (done == trainingSteps.size) " — parcours terminé, à toi de former le suivant !" else ""
        }
        val trainingCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        trainingSteps.forEachIndexed { idx, label ->
            val cb = CheckBox(ctx).apply {
                text = label
                textSize = 13f
                setTextColor(color(R.color.text_primary))
                isChecked = prefs.getBoolean("step_$idx", false)
                setPadding(0, dp(4), 0, dp(4))
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean("step_$idx", checked).apply()
                    refreshProgress()
                }
            }
            trainingCard.addView(cb)
        }
        root.addView(trainingCard)
        refreshProgress()

        // Recherche dans les modules.
        val search = EditText(ctx).apply {
            hint = "Chercher dans la boîte à outils…"
            textSize = 13.5f
            setTextColor(color(R.color.text_primary))
            setHintTextColor(color(R.color.text_muted))
            setBackgroundResource(R.drawable.bg_input)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14); bottomMargin = dp(8) }
        }
        root.addView(search)

        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)

        fun renderModules(query: String) {
            list.removeAllViews()
            val q = query.trim()
            val shown = modules.filter {
                q.isEmpty() || it.title.contains(q, true) || it.body.contains(q, true)
            }
            if (shown.isEmpty()) {
                list.addView(text("Aucun module ne correspond à « $q ».", 13f, R.color.text_secondary))
                return
            }
            shown.forEachIndexed { idx, module ->
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(R.drawable.bg_card)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                }
                val body = text(module.body, 13.5f, R.color.text_primary).apply {
                    setPadding(0, dp(8), 0, 0)
                    // Premier module ouvert, et tout ouvert pendant une recherche.
                    visibility = if (idx == 0 || q.isNotEmpty()) View.VISIBLE else View.GONE
                }
                val title = text("", 15f, R.color.text_primary, true)
                fun refreshTitle() {
                    val arrow = if (body.visibility == View.VISIBLE) "▾" else "▸"
                    title.text = "$arrow ${module.title}"
                }
                refreshTitle()
                title.gravity = Gravity.CENTER_VERTICAL
                title.setOnClickListener {
                    body.visibility = if (body.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    refreshTitle()
                }
                card.addView(title)
                card.addView(body)
                list.addView(card)
            }
        }
        renderModules("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderModules(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        root.addView(text(
            "Condensé rédigé à partir de https://7030.fr/ — la démarche 7030.fr® " +
                "et l'équilibre managérial 70/30 de Cyrille Tichy. " +
                "Prenez soin de vous, de votre sérénité !",
            12f, R.color.text_muted
        ).apply { setPadding(0, dp(6), 0, dp(18)) })
    }
}
