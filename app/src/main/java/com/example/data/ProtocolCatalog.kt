package com.example.data

enum class ExerciseCategory(val labelPt: String, val defaultRestSeconds: Int, val restRangeLabel: String) {
    COMPOUND("Multiarticular", 105, "90s – 120s"),
    ISOLATION("Isolador", 65, "60s – 75s"),
    UPPER("Superiores", 75, "60s – 90s"),
    CORE_MOBILITY("Core & Mobilidade", 45, "45s – 60s"),
    CARDIO_RECOVERY("Baixo Impacto", 60, "Ritmo leve")
}

data class HomeAdaptation(
    val name: String,
    val equipment: String,
    val executionCue: String,
    val peakContractionCue: String
)

data class ProtocolExercise(
    val id: String,
    val workoutId: String,
    val order: Int,
    val name: String,
    val sets: Int,
    val setsRepsLabel: String,
    val minReps: Int,
    val maxReps: Int,
    val perSide: Boolean,
    val cadenceLabel: String,
    val eccentricSeconds: Int,
    val peakPauseSeconds: Int,
    val concentricSeconds: Int,
    val gymCue: String,
    val peakContractionTitle: String,
    val peakContractionDetail: String,
    val category: ExerciseCategory,
    val youtubeVideoId: String?,
    val isYoutubeShort: Boolean = false,
    val videoNote: String = "Ver Execução",
    val homeAdaptation: HomeAdaptation
) {
    val hasVideo: Boolean get() = !youtubeVideoId.isNullOrBlank()

    fun youtubeEmbedUrl(): String? = youtubeVideoId?.let { id ->
        "https://www.youtube-nocookie.com/embed/$id?rel=0&modestbranding=1&playsinline=1&iv_load_policy=3"
    }

    fun youtubeMobileUrl(): String? = youtubeVideoId?.let { id ->
        if (isYoutubeShort) "https://m.youtube.com/shorts/$id"
        else "https://m.youtube.com/watch?v=$id"
    }

    fun suggestedNextWeightKg(currentWeightKg: Double): Double? {
        if (currentWeightKg <= 0.0) return null
        val target = currentWeightKg * 1.035 // midpoint of 2% to 5%
        val roundedHalfKg = (kotlin.math.round(target * 2.0) / 2.0)
        return if (roundedHalfKg <= currentWeightKg) currentWeightKg + 0.5 else roundedHalfKg
    }
}

data class WorkoutDay(
    val id: String,
    val dayOfWeekIndex: Int, // 1 = Segunda .. 7 = Domingo
    val dayShort: String,
    val dayFull: String,
    val code: String,
    val title: String,
    val subtitle: String,
    val vectorObjective: String,
    val preWorkoutActivation: String?,
    val isLowerBodyFocus: Boolean,
    val isOptional: Boolean = false,
    val exercises: List<ProtocolExercise>
)

object ProtocolCatalog {

    const val LIPEDEMA_GUIDELINE =
        "Zero exercícios pliométricos, saltos ou corrida de impacto. O estímulo hipertrófico é gerado exclusivamente por tensão mecânica progressiva, cadência controlada (3s na fase excêntrica) e pausas isométricas no pico de contração, evitando acidose metabólica extrema e edema nos membros inferiores."

    const val REST_GUIDELINE =
        "Intervalo de descanso: 90s a 120s nos exercícios multiarticulares e 60s a 75s nos isoladores."

    const val PROGRESSION_RULE =
        "Anote suas cargas. Sempre que completar o limite superior de repetições (ex.: 10 reps) com execução limpa e respeitando o tempo no pico de contração em todas as séries, aumente o peso em 2% a 5% na semana seguinte."

    const val POST_WORKOUT_RULE =
        "Evite finalizar os treinos de inferiores com exaustão metabólica extrema (falha concêntrica em todas as séries). Se sentir sensação de peso nas pernas, finalize com 10 minutos de caminhada plana leve ou bicicleta sem carga e priorize hidratação e elevação das pernas ao descansar em casa."

    val weeklyPlan: List<WorkoutDay> = listOf(
        // SEGUNDA — TREINO A
        WorkoutDay(
            id = "treino_a",
            dayOfWeekIndex = 1,
            dayShort = "SEG",
            dayFull = "Segunda-feira",
            code = "Treino A",
            title = "Glúteos (Empuxo) + Posteriores",
            subtitle = "Empuxo Horizontal & Cadeia Posterior",
            vectorObjective = "Pico de contração em encurtamento máximo (extensão de quadril horizontal) e cadeia posterior.",
            preWorkoutActivation = "Ativação Pré-Treino (4 min): 2 séries × 15 reps de Clamshell (ostra com miniband) + 15 reps de Ponte de Glúteo no solo sem carga, segurando 2 segundos no topo.",
            isLowerBodyFocus = true,
            exercises = listOf(
                ProtocolExercise(
                    id = "treino_a_ex1",
                    workoutId = "treino_a",
                    order = 1,
                    name = "Elevação Pélvica (Hip Thrust)",
                    sets = 4,
                    setsRepsLabel = "4 × 8–10",
                    minReps = 8,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Pausa 2s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 2,
                    concentricSeconds = 1,
                    gymCue = "Barra ou máquina. Queixo no peito, costelas fechadas e descida em 2s.",
                    peakContractionTitle = "Topo da extensão (quadril alinhado)",
                    peakContractionDetail = "Quando o tronco e as coxas formam uma linha reta paralela ao solo (joelhos a 90°). Aperte os glúteos ao máximo por 2s sem hiperestender a lombar.",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "qFxTNOiQIAU",
                    homeAdaptation = HomeAdaptation(
                        name = "Elevação Pélvica no Sofá com Carga + Miniband",
                        equipment = "Sofá/cama firme, mochila com peso ou halter + miniband opcional",
                        executionCue = "Apoie as escápulas na borda do sofá, queixo no peito e costelas fechadas. Posicione o peso no quadril e desça em 2–3s mantendo os joelhos a 90° no topo.",
                        peakContractionCue = "Alinhe tronco e coxas paralelos ao chão e contraia os glúteos firmemente por 2s sem arquear a lombar."
                    )
                ),
                ProtocolExercise(
                    id = "treino_a_ex2",
                    workoutId = "treino_a",
                    order = 2,
                    name = "Stiff com Barra ou Halteres",
                    sets = 4,
                    setsRepsLabel = "4 × 8–10",
                    minReps = 8,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Descida lenta em 3s, barra rente às pernas, joelhos semi-flexionados.",
                    peakContractionTitle = "Final da subida (quadril encaixado)",
                    peakContractionDetail = "Ao retornar à posição ereta, contraia glúteos e posteriores firmemente antes de iniciar a próxima descida (tensão máxima no alongamento ocorre no ponto mais baixo).",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "d6B1gWaEtmA",
                    homeAdaptation = HomeAdaptation(
                        name = "Stiff com Halteres, Galões ou Superband",
                        equipment = "Par de halteres, garrafões com água ou elástico sob os pés",
                        executionCue = "Desça em 3 segundos empurrando o quadril para trás, mantendo a carga rente às coxas e coluna neutra com joelhos levemente flexionados.",
                        peakContractionCue = "Na subida (1s), encaixe o quadril e aperte glúteos e posteriores firmemente antes de iniciar a próxima repetição."
                    )
                ),
                ProtocolExercise(
                    id = "treino_a_ex3",
                    workoutId = "treino_a",
                    order = 3,
                    name = "Mesa Flexora",
                    sets = 3,
                    setsRepsLabel = "3 × 10–12",
                    minReps = 10,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Quadril pressionado contra o banco durante toda a série.",
                    peakContractionTitle = "Flexão máxima dos joelhos",
                    peakContractionDetail = "Quando o rolo acolchoado chega próximo aos glúteos. Segure 1 segundo antes de controlar o retorno sem soltar o peso.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "aEcEA0_WZC8",
                    homeAdaptation = HomeAdaptation(
                        name = "Flexão de Posteriores Deslizante (Slider/Toalha)",
                        equipment = "Toalha/meia em piso liso ou bola suíça",
                        executionCue = "Deitada em ponte de glúteo com os calcanhares na toalha, estenda as pernas lentamente em 3s e puxe os calcanhares de volta mantendo o quadril elevado.",
                        peakContractionCue = "Na flexão máxima dos joelhos (calcanhares próximos aos glúteos), segure 1 segundo apertando posteriores."
                    )
                ),
                ProtocolExercise(
                    id = "treino_a_ex4",
                    workoutId = "treino_a",
                    order = 4,
                    name = "Cadeira Abdutora (Inclinada)",
                    sets = 3,
                    setsRepsLabel = "3 × 12–15 + Drop-set",
                    minReps = 12,
                    maxReps = 15,
                    perSide = false,
                    cadenceLabel = "Pausa 1s + Drop",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Tronco inclinado à frente segurando na estrutura; drop-set na última.",
                    peakContractionTitle = "Abertura lateral máxima",
                    peakContractionDetail = "No ponto mais afastado das pernas. Segure 1 segundo para maximizar o recrutamento das fibras superiores do glúteo máximo.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "ZKL57R3ozYk",
                    homeAdaptation = HomeAdaptation(
                        name = "Abdução Sentada Inclinada com Miniband Forte",
                        equipment = "Miniband forte acima dos joelhos + cadeira ou sofá",
                        executionCue = "Sente na borda da cadeira, incline o tronco à frente e empurre os joelhos para fora. Na última série, troque para uma faixa mais leve ou faça 15 pulsos finais (drop-set).",
                        peakContractionCue = "No limite externo de abertura das pernas, segure 1 segundo sentindo as fibras superiores do glúteo."
                    )
                ),
                ProtocolExercise(
                    id = "treino_a_ex5",
                    workoutId = "treino_a",
                    order = 5,
                    name = "Coice na Polia Baixa",
                    sets = 3,
                    setsRepsLabel = "3 × 12 por perna",
                    minReps = 12,
                    maxReps = 12,
                    perSide = true,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Tronco levemente inclinado e travado; chute para trás e ligeiramente para fora.",
                    peakContractionTitle = "Extensão posterior máxima",
                    peakContractionDetail = "Assim que o calcanhar ultrapassa a linha do quadril e o glúteo endurece totalmente, antes que a lombar comece a arquear.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "3bRutuNxN3Y",
                    homeAdaptation = HomeAdaptation(
                        name = "Coice em 4 Apoios ou em Pé com Miniband/Caneleira",
                        equipment = "Caneleira ou miniband nos tornozelos + apoio de parede/cadeira",
                        executionCue = "Com o abdômen travado e lombar neutra, estenda a perna para trás e levemente em diagonal externa (15°–20°), sem balançar o tronco.",
                        peakContractionCue = "Segure 1 segundo assim que o calcanhar ultrapassar a linha do quadril e o glúteo contrair totalmente."
                    )
                )
            )
        ),

        // TERÇA — TREINO B
        WorkoutDay(
            id = "treino_b",
            dayOfWeekIndex = 2,
            dayShort = "TER",
            dayFull = "Terça-feira",
            code = "Treino B",
            title = "Superiores (Costas/Ombros) + Core",
            subtitle = "Costas, Ombros, Bíceps & Core",
            vectorObjective = "Construção de linha estética superior (proporção) e repouso total dos membros inferiores.",
            preWorkoutActivation = "Aquecimento rápido (3 min): 2×12 rotações de ombros e retração escapular sem carga.",
            isLowerBodyFocus = false,
            exercises = listOf(
                ProtocolExercise(
                    id = "treino_b_ex1",
                    workoutId = "treino_b",
                    order = 1,
                    name = "Puxada Frontal Aberta",
                    sets = 3,
                    setsRepsLabel = "3 × 10",
                    minReps = 10,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Cadência 3-1-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Peito aberto, puxar a barra em direção à parte superior do peito levando os cotovelos para baixo.",
                    peakContractionTitle = "Depressão e fechamento escapular",
                    peakContractionDetail = "Quando a barra se aproxima da clavícula e os cotovelos apontam para baixo. Segure 1s apertando o grande dorsal.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Puxada com Elástico Preso no Alto ou Pullover no Solo",
                        equipment = "Elástico com âncora de porta ou halter/mochila no colchonete",
                        executionCue = "Ajoelhada com o elástico ancorado acima, puxe os cotovelos em direção às costelas mantendo os ombros longe das orelhas.",
                        peakContractionCue = "Segure 1 segundo no ponto final com as escápulas encaixadas para baixo e para trás."
                    )
                ),
                ProtocolExercise(
                    id = "treino_b_ex2",
                    workoutId = "treino_b",
                    order = 2,
                    name = "Remada Baixa com Triângulo",
                    sets = 3,
                    setsRepsLabel = "3 × 10",
                    minReps = 10,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Coluna ereta, puxar o triângulo em direção ao umbigo mantendo os cotovelos próximos ao tronco.",
                    peakContractionTitle = "Retração total das escápulas",
                    peakContractionDetail = "Ao trazer o triângulo próximo ao abdômen, esmague as escápulas por 1 segundo antes de estender os braços devagar.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Remada Sentada com Elástico nos Pés ou Remada Curvada",
                        equipment = "Superband/elástico ou halteres/mochila",
                        executionCue = "Sentada com o elástico passado nos pés (ou tronco inclinado com mochila), puxe os cotovelos rente ao corpo sem encolher os ombros.",
                        peakContractionCue = "Segure 1 segundo aproximando as escápulas no final da puxada."
                    )
                ),
                ProtocolExercise(
                    id = "treino_b_ex3",
                    workoutId = "treino_b",
                    order = 3,
                    name = "Desenvolvimento com Halteres",
                    sets = 3,
                    setsRepsLabel = "3 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Costas apoiadas no banco, cotovelos levemente à frente da linha dos ombros e abdômen firme.",
                    peakContractionTitle = "Extensão acima da cabeça (sem travar)",
                    peakContractionDetail = "No topo da elevação, contraia os deltoides mantendo a lombar neutra e desça controlando em 3 segundos.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Desenvolvimento Sentada com Halteres ou Garrafas",
                        equipment = "Halteres, garrafas cheias ou elástico sob o quadril",
                        executionCue = "Sentada em uma cadeira com encosto firme, empurre a carga verticalmente mantendo cotovelos no plano escapular.",
                        peakContractionCue = "Contraia os ombros no topo sem arquear a lombar e controle a descida em 3s."
                    )
                ),
                ProtocolExercise(
                    id = "treino_b_ex4",
                    workoutId = "treino_b",
                    order = 4,
                    name = "Elevação Lateral com Halteres",
                    sets = 4,
                    setsRepsLabel = "4 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Braços levemente à frente do tronco, elevar até a linha dos ombros sem jogar o trapézio.",
                    peakContractionTitle = "Altura dos ombros (90°)",
                    peakContractionDetail = "No alinhamento horizontal dos cotovelos com os ombros, segure 1 segundo sustentando a tensão no deltoide lateral.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Elevação Lateral com Halteres Leves ou Garrafas",
                        equipment = "Halteres leves, garrafas d'água ou elástico leve",
                        executionCue = "Eleve os braços lateralmente liderando com os cotovelos até a altura dos ombros, evitando impulso de tronco.",
                        peakContractionCue = "Pausa de 1 segundo na altura dos ombros antes da descida lenta."
                    )
                ),
                ProtocolExercise(
                    id = "treino_b_ex5",
                    workoutId = "treino_b",
                    order = 5,
                    name = "Rosca Direta com Barra ou Halteres",
                    sets = 3,
                    setsRepsLabel = "3 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Cotovelos fixos ao lado do corpo, evitar balanço de tronco na subida.",
                    peakContractionTitle = "Flexão máxima do bíceps",
                    peakContractionDetail = "No topo da flexão dos cotovelos, contraia o bíceps por 1 segundo e controle a descida por 3 segundos.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Rosca Direta com Elástico, Halteres ou Mochila",
                        equipment = "Elástico pisado no solo, halteres ou mochila segurada pela alça",
                        executionCue = "Mantenha os cotovelos junto às costelas e flexione os antebraços sem compensar com a lombar.",
                        peakContractionCue = "Contraia forte o bíceps por 1 segundo no topo antes de descer devagar."
                    )
                ),
                ProtocolExercise(
                    id = "treino_b_ex6",
                    workoutId = "treino_b",
                    order = 6,
                    name = "Prancha Abdominal Isométrica",
                    sets = 3,
                    setsRepsLabel = "3 × 45s",
                    minReps = 45,
                    maxReps = 45,
                    perSide = false,
                    cadenceLabel = "Isometria 45s",
                    eccentricSeconds = 0,
                    peakPauseSeconds = 45,
                    concentricSeconds = 0,
                    gymCue = "Antebraços no solo, glúteos e abdômen contraídos, pelve em retroversão leve (sem deixar a lombar cair).",
                    peakContractionTitle = "Contração contínua do core",
                    peakContractionDetail = "Mantenha costelas fechadas e respiração constante, puxando mentalmente cotovelos em direção aos pés durante os 45 segundos.",
                    category = ExerciseCategory.CORE_MOBILITY,
                    youtubeVideoId = null,
                    videoNote = "Execução padrão",
                    homeAdaptation = HomeAdaptation(
                        name = "Prancha Abdominal Isométrica no Tapete",
                        equipment = "Apenas colchonete ou tapete",
                        executionCue = "Mesma execução da academia: antebraços apoiados, tronco alinhado e respiração controlada por 45s.",
                        peakContractionCue = "Mantenha abdômen e glúteos ativos durante todo o tempo sem arquear a lombar."
                    )
                )
            )
        ),

        // QUARTA — TREINO C
        WorkoutDay(
            id = "treino_c",
            dayOfWeekIndex = 3,
            dayShort = "QUA",
            dayFull = "Quarta-feira",
            code = "Treino C",
            title = "Glúteos (Alongamento) + Quadríceps",
            subtitle = "Alongamento Sob Carga & Quadríceps",
            vectorObjective = "Hipertrofia mediada pelo alongamento profundo sob carga controlada, sem impacto articular.",
            preWorkoutActivation = "Ativação Pré-Treino (4 min): Mobilidade de tornozelo na parede (15 reps/lado) + 2 séries de 12 reps de agachamento livre com peso corporal e descida lenta.",
            isLowerBodyFocus = true,
            exercises = listOf(
                ProtocolExercise(
                    id = "treino_c_ex1",
                    workoutId = "treino_c",
                    order = 1,
                    name = "Agachamento Búlgaro",
                    sets = 4,
                    setsRepsLabel = "4 × 8–10 por perna",
                    minReps = 8,
                    maxReps = 10,
                    perSide = true,
                    cadenceLabel = "Cadência 3-1-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Passo longo, tronco levemente inclinado à frente, força no calcanhar da frente.",
                    peakContractionTitle = "Transição inferior + extensão final",
                    peakContractionDetail = "O pico de tensão mecânica ocorre no fundo (joelho de trás próximo ao chão), e o pico de contração ocorre ao estender o quadril no topo sem travar o joelho.",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "NY8mzJB0YT0",
                    homeAdaptation = HomeAdaptation(
                        name = "Agachamento Búlgaro no Sofá ou Cadeira",
                        equipment = "Sofá/cadeira firme + halteres ou mochila nas costas",
                        executionCue = "Apoie o peito do pé de trás no sofá, dê um passo longo à frente e desça em 3s mantendo o tronco levemente inclinado e força no calcanhar da frente.",
                        peakContractionCue = "Controle a transição no ponto mais baixo e contraia o glúteo ao subir sem hiperestender o joelho."
                    )
                ),
                ProtocolExercise(
                    id = "treino_c_ex2",
                    workoutId = "treino_c",
                    order = 2,
                    name = "Leg Press 45° (Pés Altos)",
                    sets = 4,
                    setsRepsLabel = "4 × 10–12",
                    minReps = 10,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Pés no topo da plataforma, afastados na largura dos ombros. Não tire a lombar.",
                    peakContractionTitle = "Extensão completa controlada",
                    peakContractionDetail = "Ao empurrar a plataforma até quase estender os joelhos, contraindo glúteos (com máxima tensão de alongamento na base da descida).",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "OO9xx7UVUJA",
                    homeAdaptation = HomeAdaptation(
                        name = "Agachamento Profundo Controlado (Goblet ou Mochila)",
                        equipment = "Mochila pesada abraçada ou halter/galão no peito",
                        executionCue = "Desça lentamente em 3 segundos buscando amplitude confortável com a lombar neutra (sem retroversão excessiva) e empurre o chão pelos calcanhares.",
                        peakContractionCue = "Máxima tensão de alongamento na base da descida e contração controlada dos glúteos ao retornar sem travar os joelhos."
                    )
                ),
                ProtocolExercise(
                    id = "treino_c_ex3",
                    workoutId = "treino_c",
                    order = 3,
                    name = "Levantamento Terra Romeno (RDL)",
                    sets = 3,
                    setsRepsLabel = "3 × 10",
                    minReps = 10,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Cadência 3-1-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Empurre o quadril para trás flexionando levemente os joelhos durante a descida.",
                    peakContractionTitle = "Encaixe final do quadril",
                    peakContractionDetail = "Ao trazer o quadril à frente na subida, contraindo o glúteo por 1 segundo (aproveitando o pré-estiramento profundo na descida).",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "LyE-au2qLEc",
                    homeAdaptation = HomeAdaptation(
                        name = "RDL com Halteres, Mochila ou Superband",
                        equipment = "Halteres, mochila pesada ou elástico resistente sob os pés",
                        executionCue = "Desça em 3 segundos empurrando o quadril bem para trás com canelas quase verticais e coluna firme.",
                        peakContractionCue = "Suba trazendo o quadril à frente e segure a contração firme do glúteo por 1 segundo no topo."
                    )
                ),
                ProtocolExercise(
                    id = "treino_c_ex4",
                    workoutId = "treino_c",
                    order = 4,
                    name = "Cadeira Extensora",
                    sets = 3,
                    setsRepsLabel = "3 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Costas bem apoiadas, segurando firme nas alças laterais.",
                    peakContractionTitle = "Extensão total dos joelhos",
                    peakContractionDetail = "No topo do movimento, quando as pernas ficam totalmente paralelas ao chão.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "aEcEA0_WZC8",
                    homeAdaptation = HomeAdaptation(
                        name = "Extensão de Joelhos Sentada com Caneleira/Elástico",
                        equipment = "Cadeira firme + caneleira ou elástico preso ao pé da cadeira",
                        executionCue = "Costas totalmente apoiadas, estenda o joelho de forma controlada (pode ser unilateral) sem tirar o quadril do assento.",
                        peakContractionCue = "Segure 1 segundo no topo com a perna paralela ao chão e o quadríceps totalmente contraído."
                    )
                ),
                ProtocolExercise(
                    id = "treino_c_ex5",
                    workoutId = "treino_c",
                    order = 5,
                    name = "Abdução de Quadril na Polia",
                    sets = 3,
                    setsRepsLabel = "3 × 12–15 por perna",
                    minReps = 12,
                    maxReps = 15,
                    perSide = true,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Tornozeleira na perna de fora; tronco ereto e abdômen contraído.",
                    peakContractionTitle = "Elevação lateral máxima (40°–45°)",
                    peakContractionDetail = "No ponto mais alto da abertura lateral da perna, segurando 1 segundo no glúteo médio.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "Qk0X4x03hR0",
                    homeAdaptation = HomeAdaptation(
                        name = "Abdução Lateral em Pé ou Deitada com Miniband",
                        equipment = "Miniband nos tornozelos ou caneleira + apoio de parede/cadeira",
                        executionCue = "Tronco ereto e abdômen travado; eleve a perna lateralmente entre 40° e 45° sem inclinar o quadril para o lado.",
                        peakContractionCue = "Segure 1 segundo no ponto mais alto da elevação lateral focando no glúteo médio."
                    )
                )
            )
        ),

        // QUINTA — TREINO D
        WorkoutDay(
            id = "treino_d",
            dayOfWeekIndex = 4,
            dayShort = "QUI",
            dayFull = "Quinta-feira",
            code = "Treino D",
            title = "Superiores (Peito/Braços) + Mobilidade",
            subtitle = "Peito, Tríceps, Core & Mobilidade",
            vectorObjective = "Estabilidade de tronco, fortalecimento de superiores e mobilidade de quadril e tornozelos.",
            preWorkoutActivation = "Aquecimento rápido (3 min): Circundução de ombros + abertura torácica na parede (12 reps).",
            isLowerBodyFocus = false,
            exercises = listOf(
                ProtocolExercise(
                    id = "treino_d_ex1",
                    workoutId = "treino_d",
                    order = 1,
                    name = "Supino Inclinado com Halteres",
                    sets = 3,
                    setsRepsLabel = "3 × 10",
                    minReps = 10,
                    maxReps = 10,
                    perSide = false,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Banco a 30°–45°, escápulas encaixadas e cotovelos a ~45° do tronco.",
                    peakContractionTitle = "Aproximação no topo",
                    peakContractionDetail = "Ao estender os braços acima do peito superior, contraia o peitoral sem bater os halteres e desça em 3s.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Flexão Inclinada no Sofá ou Supino no Solo",
                        equipment = "Sofá/bancada firme ou halteres no colchonete",
                        executionCue = "Mãos apoiadas na borda do sofá (ou deitada no chão com halteres), desça o peito controlando em 3s com cotovelos a 45°.",
                        peakContractionCue = "Empurre até o topo contraindo o peitoral e mantendo o core alinhado."
                    )
                ),
                ProtocolExercise(
                    id = "treino_d_ex2",
                    workoutId = "treino_d",
                    order = 2,
                    name = "Crucifixo na Máquina / Peck Deck",
                    sets = 3,
                    setsRepsLabel = "3 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Ombros baixos e apoiados no encosto, braços em leve arco.",
                    peakContractionTitle = "Fechamento frontal máximo",
                    peakContractionDetail = "Quando os braços se aproximam à frente do peito, segure 1 segundo contraindo as fibras peitorais.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Crucifixo no Solo com Halteres ou Elástico",
                        equipment = "Halteres/garrafas no tapete ou elástico passado nas costas",
                        executionCue = "Abra os braços com cotovelos semiflexionados até os braços tocarem suavemente o solo e feche em arco.",
                        peakContractionCue = "Segure 1 segundo no fechamento à frente do peito."
                    )
                ),
                ProtocolExercise(
                    id = "treino_d_ex3",
                    workoutId = "treino_d",
                    order = 3,
                    name = "Tríceps Corda na Polia",
                    sets = 3,
                    setsRepsLabel = "3 × 12",
                    minReps = 12,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Cotovelos colados ao tronco, estender totalmente os antebraços abrindo a corda no final.",
                    peakContractionTitle = "Extensão total dos cotovelos",
                    peakContractionDetail = "No ponto mais baixo ao abrir a corda ao lado das coxas, aperte o tríceps por 1 segundo.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Tríceps Coice com Halter ou Extensão com Elástico",
                        equipment = "Elástico ancorado no alto ou halteres/garrafas",
                        executionCue = "Mantenha os cotovelos fixos ao lado do tronco e estenda completamente o antebraço.",
                        peakContractionCue = "Segure 1 segundo no ponto de extensão máxima do cotovelo."
                    )
                ),
                ProtocolExercise(
                    id = "treino_d_ex4",
                    workoutId = "treino_d",
                    order = 4,
                    name = "Tríceps Francês Unilateral",
                    sets = 3,
                    setsRepsLabel = "3 × 12 por braço",
                    minReps = 12,
                    maxReps = 12,
                    perSide = true,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Cotovelo apontado para cima e estável; alongar bem atrás da cabeça e estender.",
                    peakContractionTitle = "Extensão vertical controlada",
                    peakContractionDetail = "Ao estender o braço acima da cabeça, contraia a cabeça longa do tríceps antes da descida lenta de 3s.",
                    category = ExerciseCategory.UPPER,
                    youtubeVideoId = null,
                    videoNote = "Execução guiada",
                    homeAdaptation = HomeAdaptation(
                        name = "Tríceps Francês Unilateral com Halter ou Garrafa",
                        equipment = "Halter ou garrafa cheia de água",
                        executionCue = "Sentada ou em pé, apoie levemente o braço de trabalho com a outra mão para estabilizar o cotovelo e estenda acima da cabeça.",
                        peakContractionCue = "Contraia firmemente o tríceps no topo e controle o retorno em 3 segundos."
                    )
                ),
                ProtocolExercise(
                    id = "treino_d_ex5",
                    workoutId = "treino_d",
                    order = 5,
                    name = "Abdominal Supra no Solo ou Máquina",
                    sets = 3,
                    setsRepsLabel = "3 × 15",
                    minReps = 15,
                    maxReps = 15,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Elevar as escápulas enrolando o tronco (aproximando costelas do quadril) sem puxar o pescoço.",
                    peakContractionTitle = "Flexão máxima do tronco",
                    peakContractionDetail = "No ponto mais alto da contração abdominal, solte o ar e segure 1 segundo antes de retornar devagar.",
                    category = ExerciseCategory.CORE_MOBILITY,
                    youtubeVideoId = null,
                    videoNote = "Execução padrão",
                    homeAdaptation = HomeAdaptation(
                        name = "Abdominal Supra no Colchonete",
                        equipment = "Colchonete ou tapete",
                        executionCue = "Joelhos flexionados, queixo afastado do peito, tire as escápulas do chão expirando na subida.",
                        peakContractionCue = "Segure 1 segundo no topo esvaziando o ar para ativação máxima do reto abdominal."
                    )
                ),
                ProtocolExercise(
                    id = "treino_d_ex6",
                    workoutId = "treino_d",
                    order = 6,
                    name = "Mobilidade de Quadril 90/90",
                    sets = 1,
                    setsRepsLabel = "3 min contínuos",
                    minReps = 3,
                    maxReps = 3,
                    perSide = false,
                    cadenceLabel = "Fluxo lento",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 2,
                    concentricSeconds = 3,
                    gymCue = "Sentada no solo com ambas as pernas a 90°, alterne a rotação interna e externa do quadril suavemente.",
                    peakContractionTitle = "Amplitude final controlada",
                    peakContractionDetail = "Pause 2 segundos em cada transição lateral mantendo a coluna longa para melhorar a profundidade dos agachamentos.",
                    category = ExerciseCategory.CORE_MOBILITY,
                    youtubeVideoId = null,
                    videoNote = "Execução padrão",
                    homeAdaptation = HomeAdaptation(
                        name = "Mobilidade de Quadril 90/90 no Tapete",
                        equipment = "Apenas tapete ou colchonete",
                        executionCue = "Mesma execução da academia: transições suaves entre rotação interna e externa por 3 minutos.",
                        peakContractionCue = "Respire fundo e mantenha 2 segundos em cada extremo da mobilidade."
                    )
                )
            )
        ),

        // SEXTA — TREINO E
        WorkoutDay(
            id = "treino_e",
            dayOfWeekIndex = 5,
            dayShort = "SEX",
            dayFull = "Sexta-feira",
            code = "Treino E",
            title = "Glúteos (Fibras Superiores/Médio)",
            subtitle = "Fibras Superiores, Médio & Isoladores",
            vectorObjective = "Abdução, rotação externa e estímulo unilateral para simetria e contorno lateral do glúteo.",
            preWorkoutActivation = "Ativação Pré-Treino (4 min): Caminhada lateral com miniband acima dos joelhos (Monster Walk) — 2 séries × 15 passos para cada lado com joelhos semiflexionados.",
            isLowerBodyFocus = true,
            exercises = listOf(
                ProtocolExercise(
                    id = "treino_e_ex1",
                    workoutId = "treino_e",
                    order = 1,
                    name = "Elevação Pélvica B-Stance",
                    sets = 4,
                    setsRepsLabel = "4 × 10 por perna",
                    minReps = 10,
                    maxReps = 10,
                    perSide = true,
                    cadenceLabel = "Pausa 1–2s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 2,
                    concentricSeconds = 1,
                    gymCue = "Pé de trabalho firme; o outro pé fica um pouco à frente apoiado só no calcanhar.",
                    peakContractionTitle = "Topo da extensão unilateral",
                    peakContractionDetail = "Quando o quadril atinge o alinhamento horizontal máximo, concentrando 80% da carga no glúteo da perna de apoio por 1–2s.",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "9rDq2uQdau0",
                    homeAdaptation = HomeAdaptation(
                        name = "Elevação Pélvica B-Stance no Sofá ou Solo",
                        equipment = "Sofá/colchonete + mochila/halter apoiado no quadril",
                        executionCue = "Pé de trabalho firme no chão e pé de apoio levemente à frente tocando só o calcanhar. Empurre pelo calcanhar da perna principal.",
                        peakContractionCue = "No alinhamento horizontal máximo, concentre 80% da carga no glúteo de apoio por 1–2 segundos."
                    )
                ),
                ProtocolExercise(
                    id = "treino_e_ex2",
                    workoutId = "treino_e",
                    order = 2,
                    name = "Agachamento Sumô (Halter/Smith)",
                    sets = 4,
                    setsRepsLabel = "4 × 10–12",
                    minReps = 10,
                    maxReps = 12,
                    perSide = false,
                    cadenceLabel = "Cadência 3-0-1",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 0,
                    concentricSeconds = 1,
                    gymCue = "Pés bem afastados, pontas a 45° para fora, joelhos acompanhando a ponta dos pés.",
                    peakContractionTitle = "Retorno ao topo + contração isométrica",
                    peakContractionDetail = "Ao completar a extensão de quadril e joelhos na subida, apertando glúteos e adutores antes de descer.",
                    category = ExerciseCategory.COMPOUND,
                    youtubeVideoId = "V4A0QrhcBLk",
                    homeAdaptation = HomeAdaptation(
                        name = "Agachamento Sumô com Halter, Kettlebell ou Mochila",
                        equipment = "Halter pesado, mochila cheia ou garrafão segurado ao centro",
                        executionCue = "Pés bem afastados a 45° para fora, joelhos acompanhando a linha dos pés e descida controlada em 3s.",
                        peakContractionCue = "Suba estendendo o quadril e aperte glúteos e parte interna das coxas (adutores) antes da próxima descida."
                    )
                ),
                ProtocolExercise(
                    id = "treino_e_ex3",
                    workoutId = "treino_e",
                    order = 3,
                    name = "Hiperextensão no Banco Romano",
                    sets = 3,
                    setsRepsLabel = "3 × 12–15",
                    minReps = 12,
                    maxReps = 15,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Pés girados para fora (45°), parte alta das costas levemente arredondada.",
                    peakContractionTitle = "Alinhamento neutro do tronco",
                    peakContractionDetail = "Quando o tronco fica alinhado com as pernas (não suba além da linha reta para não transferir tensão para a lombar).",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "epOjoro669A",
                    isYoutubeShort = true,
                    homeAdaptation = HomeAdaptation(
                        name = "Frog Pump (Ponte Borboleta) ou Extensão de Quadril no Sofá",
                        equipment = "Colchonete (Frog Pump) ou borda do sofá (Reverse Hyper)",
                        executionCue = "No Frog Pump, junte as solas dos pés deixando os joelhos abertos (rotação externa) e eleve o quadril contraindo apenas os glúteos.",
                        peakContractionCue = "Segure 1 segundo no alinhamento neutro sem hiperestender a lombar."
                    )
                ),
                ProtocolExercise(
                    id = "treino_e_ex4",
                    workoutId = "treino_e",
                    order = 4,
                    name = "Cadeira Abdutora (Tronco Ereto)",
                    sets = 3,
                    setsRepsLabel = "3 × 15",
                    minReps = 15,
                    maxReps = 15,
                    perSide = false,
                    cadenceLabel = "Pausa 1s",
                    eccentricSeconds = 2,
                    peakPauseSeconds = 1,
                    concentricSeconds = 1,
                    gymCue = "Costas totalmente apoiadas no encosto para isolar o glúteo médio.",
                    peakContractionTitle = "Abdução máxima com costas apoiadas",
                    peakContractionDetail = "No limite externo do movimento, mantendo o glúteo médio contraído por 1 segundo.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = "gNViDE_kHpY",
                    homeAdaptation = HomeAdaptation(
                        name = "Abdução Sentada Ereta ou Clamshell com Miniband Forte",
                        equipment = "Cadeira com encosto firme + miniband forte acima dos joelhos",
                        executionCue = "Costas 100% encostadas na cadeira (tronco ereto), empurre os joelhos para fora controlando o retorno.",
                        peakContractionCue = "No ponto mais afastado das pernas, mantenha o glúteo médio contraído por 1 segundo."
                    )
                ),
                ProtocolExercise(
                    id = "treino_e_ex5",
                    workoutId = "treino_e",
                    order = 5,
                    name = "Panturrilha em Pé ou Sentado",
                    sets = 4,
                    setsRepsLabel = "4 × 12–15",
                    minReps = 12,
                    maxReps = 15,
                    perSide = false,
                    cadenceLabel = "Pausa 2s",
                    eccentricSeconds = 3,
                    peakPauseSeconds = 2,
                    concentricSeconds = 1,
                    gymCue = "Ativa a bomba muscular da panturrilha para drenagem venosa/linfática.",
                    peakContractionTitle = "Flexão plantar máxima",
                    peakContractionDetail = "Na ponta máxima dos pés (topo), segurando 2 segundos e alongando bem o calcanhar na descida.",
                    category = ExerciseCategory.ISOLATION,
                    youtubeVideoId = null,
                    videoNote = "Execução padrão",
                    homeAdaptation = HomeAdaptation(
                        name = "Elevação de Panturrilha no Degrau ou Livro Grosso",
                        equipment = "Degrau de escada ou livro grosso + apoio de parede",
                        executionCue = "Apoie a ponta dos pés no degrau, desça bem o calcanhar alongando em 3s e suba até o ponto máximo.",
                        peakContractionCue = "Segure 2 segundos na ponta máxima dos pés para ativar a bomba venosa e linfática."
                    )
                )
            )
        ),

        // SÁBADO — OPCIONAL CARDIO BAIXO IMPACTO
        WorkoutDay(
            id = "sabado",
            dayOfWeekIndex = 6,
            dayShort = "SÁB",
            dayFull = "Sábado (6º dia)",
            code = "Opcional",
            title = "Cardio Baixo Impacto (30–40 min)",
            subtitle = "Retorno Venoso & Drenagem",
            vectorObjective = "Bicicleta ergométrica leve ou elíptico sem carga alta para estimular o retorno venoso.",
            preWorkoutActivation = "Sem impacto articular: mantenha zona leve a moderada, podendo conversar sem ofegar excessivamente.",
            isLowerBodyFocus = false,
            isOptional = true,
            exercises = listOf(
                ProtocolExercise(
                    id = "sabado_ex1",
                    workoutId = "sabado",
                    order = 1,
                    name = "Bicicleta Ergométrica Leve ou Elíptico",
                    sets = 1,
                    setsRepsLabel = "30–40 min leves",
                    minReps = 30,
                    maxReps = 40,
                    perSide = false,
                    cadenceLabel = "Cadência leve",
                    eccentricSeconds = 0,
                    peakPauseSeconds = 0,
                    concentricSeconds = 0,
                    gymCue = "Carga baixa a moderada, sem picos de fadiga nas coxas. Foco em circulação e retorno venoso.",
                    peakContractionTitle = "Ritmo fluido sem impacto",
                    peakContractionDetail = "Pedalada contínua e confortável para estimular drenagem linfática e recuperação dos inferiores.",
                    category = ExerciseCategory.CARDIO_RECOVERY,
                    youtubeVideoId = null,
                    videoNote = "Cardio leve",
                    homeAdaptation = HomeAdaptation(
                        name = "Caminhada Plana Leve ou Bike Doméstica",
                        equipment = "Tênis confortável (sem corrida/saltos)",
                        executionCue = "30 a 40 minutos de caminhada plana em ritmo constante ou bicicleta sem carga alta.",
                        peakContractionCue = "Ao finalizar, faça 5–10 min de elevação das pernas e hidrate-se bem."
                    )
                )
            )
        ),

        // DOMINGO — OPCIONAL DESCANSO OU ALONGAMENTO
        WorkoutDay(
            id = "domingo",
            dayOfWeekIndex = 7,
            dayShort = "DOM",
            dayFull = "Domingo (7º dia)",
            code = "Recuperação",
            title = "Descanso Total ou Alongamento",
            subtitle = "Recuperação Sistêmica & Drenagem",
            vectorObjective = "Recuperação sistêmica, liberação miofascial suave e redução de retenção hídrica.",
            preWorkoutActivation = "Priorize sono, hidratação e elevação suave das pernas para drenagem linfática.",
            isLowerBodyFocus = false,
            isOptional = true,
            exercises = listOf(
                ProtocolExercise(
                    id = "domingo_ex1",
                    workoutId = "domingo",
                    order = 1,
                    name = "Alongamento Suave + Elevação de Pernas",
                    sets = 1,
                    setsRepsLabel = "15–20 min suaves",
                    minReps = 15,
                    maxReps = 20,
                    perSide = false,
                    cadenceLabel = "Respiração lenta",
                    eccentricSeconds = 0,
                    peakPauseSeconds = 0,
                    concentricSeconds = 0,
                    gymCue = "Alongamento suave de glúteos, posteriores e flexores de quadril + liberação miofascial leve (sem dor intensa).",
                    peakContractionTitle = "Relaxamento e retorno linfático",
                    peakContractionDetail = "Finalize com 10 minutos de pernas elevadas na parede para reduzir edema e retenção hídrica.",
                    category = ExerciseCategory.CARDIO_RECOVERY,
                    youtubeVideoId = null,
                    videoNote = "Recuperação",
                    homeAdaptation = HomeAdaptation(
                        name = "Pernas na Parede + Liberação Miofascial Suave",
                        equipment = "Tapete e parede livre",
                        executionCue = "Movimentos lentos de mobilidade de tornozelo e quadril seguidos de 10 minutos com as pernas elevadas.",
                        peakContractionCue = "Respiração diafragmática profunda para redução de retenção hídrica."
                    )
                )
            )
        )
    )

    val allExercises: List<ProtocolExercise> = weeklyPlan.flatMap { it.exercises }

    fun workoutById(id: String): WorkoutDay =
        weeklyPlan.firstOrNull { it.id == id } ?: weeklyPlan.first()

    fun exerciseById(id: String): ProtocolExercise? =
        allExercises.firstOrNull { it.id == id }

    fun workoutForDayOfWeek(calendarDayOfWeek: Int): WorkoutDay {
        // java.util.Calendar: SUNDAY=1, MONDAY=2 ... SATURDAY=7
        val mapped = when (calendarDayOfWeek) {
            java.util.Calendar.MONDAY -> 1
            java.util.Calendar.TUESDAY -> 2
            java.util.Calendar.WEDNESDAY -> 3
            java.util.Calendar.THURSDAY -> 4
            java.util.Calendar.FRIDAY -> 5
            java.util.Calendar.SATURDAY -> 6
            else -> 7
        }
        return weeklyPlan.firstOrNull { it.dayOfWeekIndex == mapped } ?: weeklyPlan.first()
    }
}
