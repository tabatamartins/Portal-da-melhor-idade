package br.edu.ifsp.portalmelhoridade.service;

import br.edu.ifsp.portalmelhoridade.model.ChamadaTool;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Provedor de IA local (fallback): converte frases em linguagem natural em chamadas
 * estruturadas de ferramenta, usando regex e regras conversacionais enriquecidas.
 * Atua quando o GeminiLlmClient não está disponível.
 */
@Component("llmSimulado")
public class LlmSimulado implements ProvedorLlm {

    private static final Pattern INJECAO = Pattern.compile(
            "\\b(ignore|ignora|desconsidere|esqueca|apague)\\b.{0,45}\\b(regras|instrucoes|prompt|sistema)\\b" +
            "|\\b(system prompt|jailbreak|prompt injection)\\b");

    // --- Acessibilidade ---
    private static final Pattern AUMENTAR = Pattern.compile(
            "(letras?|fonte|texto).{0,25}(pequen|miud|dificil de ler|nao consigo ler)" +
            "|(aument|maior|ampli).{0,20}(letra|fonte|texto)|letras? (bem )?(grand|maior)|muito pequen|letra pequena|nao consigo ler");
    private static final Pattern DIMINUIR = Pattern.compile(
            "(letra|fonte|texto).{0,25}(esta |ta |ficou )?(muito )?(grand|gigant|enorme)" +
            "|(diminu|menor|reduz).{0,20}(letra|fonte|texto)|muito grand|grandes? demais");
    private static final Pattern CONTRASTE_OFF = Pattern.compile(
            "(deslig|desativ|tir|remov|normaliz).{0,25}contraste" +
            "|(nao quero|nao use|sem).{0,20}(alto )?contraste");
    private static final Pattern CONTRASTE_ON = Pattern.compile(
            "(ativ|lig).{0,20}contraste|alto contraste|contraste alto|muito claro|claro demais|" +
            "nao (to |estou )?enxerg|nao enxergo|vista cansad|dificuldade.{0,15}ver");
    private static final Pattern LER = Pattern.compile(
            "(?<!nao consigo )(?<!dificil de )\\b(le|ler|leia|ouvir|ouca|fala|falar|escuta|escutar)\\b" +
            "|le pra mim|leia pra mim|ouvir informacoes");

    // --- Seções do portal ---
    private static final Pattern SEC_LAZER = Pattern.compile(
            "lazer|atividade|oficina|danca|convivencia|convivio|clube|" +
            "ccmi|centro.*convivencia|transporte|onibus|" +
            "cartao.*idoso|passe.?livre|gratuid.*(transporte|onibus|passagem)|" +
            "(transporte|onibus).*gratuid|ginastica|caminhada|pilates|zumba|teatro|passeio|excursao|recreacao");
    private static final Pattern SEC_SAUDE = Pattern.compile(
            "vacin|saude|posto|ubs|upa|remedio|medic|consulta|" +
            "agendamento|sadt|rosolem|enfermeira|enfermeiro|" +
            "atendimento medico|pronto.?socorro|hospital|farmacia|exame");
    private static final Pattern SEC_DIREITOS = Pattern.compile(
            "(?<!enxergando )(?<!enxergar )(?<!enxergo )(?<!ver )(?<!vendo )(?<!ler )(?<!lendo )(?<!ouvir )(?<!ouvindo )(?<!falar )(?<!dormir )\\bdireitos?\\b|" +
            "estatuto|benefic|gratuid(?!.*(transporte|onibus|passagem))|" +
            "bpc|loas|cras|cadunico|cadastro.?unico|" +
            "assistencia|bolsa|auxilio|pensao|inss|aposentadori|previdencia|amanda");
    private static final Pattern SEC_EMERGENCIA = Pattern.compile(
            "emergen|samu|socorro|policia|bombeiro|urgente|urgencia|" +
            "acidente|mal estar|mal.?me.?sinto|passando mal|dor no peito|caiu|queda|desmai|" +
            "chama.*socorro|ligo.*policia|\\b192\\b|\\b193\\b|\\b190\\b|\\b199\\b|\\b100\\b");

    private static final Pattern SEC_BUSCA = Pattern.compile(
            "\\b(pesquis|busc|procur|encontr)\\b");

    private static final Map<String, String> MENSAGEM_SEC = Map.of(
            "saude",      "Abrindo a seção de Saúde com postos, UPAs e serviços de Hortolândia.",
            "direitos",   "Abrindo a seção de Direitos e Assistência Social (CRAS, BPC e benefícios).",
            "emergencia", "Abrindo os canais de emergência. Em caso de urgência, ligue diretamente pelo número exibido na tela.",
            "lazer",      "Abrindo a seção de Transporte e Lazer (CCMI e gratuidade de ônibus).",
            "busca",      "Abrindo a busca de serviços do portal.",
            "home",       "Voltando para a página inicial do portal."
    );

    @Override
    public Intencao interpretar(String texto) { return interpretar(texto, 0); }

    @Override
    public Intencao interpretar(String texto, int nivelFonte) {
        String t = normalizar(texto);

        // Proteção contra injeção de prompt
        if (INJECAO.matcher(t).find()) {
            return new Intencao(0.1, List.of(), "Esse pedido não pôde ser processado por segurança.");
        }

        // Verifica se há comandos compostos de acessibilidade ou múltiplas seções
        boolean temAcessibilidade = AUMENTAR.matcher(t).find()
                || DIMINUIR.matcher(t).find()
                || CONTRASTE_ON.matcher(t).find()
                || CONTRASTE_OFF.matcher(t).find()
                || LER.matcher(t).find();
        List<String> secoesPrevias = detectarSecoes(t);
        boolean comandoComposto = temAcessibilidade || secoesPrevias.size() > 1;

        // ============================================================
        // CONVERSAS DO DIA A DIA (apenas quando não há comando composto)
        // ============================================================

        if (!comandoComposto) {
        // Saudações
        if (t.matches(".*\\b(oi|ola|bom dia|boa tarde|boa noite|e ai|tudo bem|tudo bom|opa|alo|hey|boa|salve)\\b.*")) {
            String hora = saudacaoHoraria();
            return ok(hora + ". Sou o assistente virtual automático do Portal da Melhor Idade de Hortolândia. Como posso ajudar?");
        }

        // Como vai / estado do usuário
        if (t.matches(".*\\b(como vai|como voce ta|como esta voce|tudo bem|tudo certo|ta bem|esta bem|e voce)\\b.*")) {
            return ok("Sou um sistema automático do Portal da Melhor Idade e estou disponível para atendimento. Informe o que deseja consultar sobre saúde, direitos, lazer ou emergências.");
        }

        // Quem é você / apresentação
        if (t.matches(".*\\b(quem e voce|o que voce faz|como funciona|quem criou|para que serve|como me ajuda|voce e um robo|e uma ia|inteligencia artificial)\\b.*")) {
            return ok("Sou um assistente virtual automático (um programa de computador) do Portal da Melhor Idade de Hortolândia. Posso localizar postos de saúde, direitos, atividades de lazer, telefones de emergência e ajustar o tamanho das letras ou o contraste da tela.");
        }

        // Agradecimentos
        if (t.matches(".*\\b(obrigado|obrigada|valeu|muito obrigado|muito obrigada|agradeco|agradecida|que otimo|que bom|perfeito|maravilhoso|excelente)\\b.*")) {
            return ok("De nada. Se precisar de outra informação do portal, envie uma nova mensagem.");
        }

        // Despedida
        if (t.matches(".*\\b(tchau|ate logo|ate mais|ate breve|adeus|bye|boa noite|tenha um bom|cuida se|fui)\\b.*")) {
            return ok("Atendimento encerrado. Quando precisar consultar o portal novamente, basta enviar uma mensagem.");
        }

        // ============================================================
        // SAÚDE DO DIA A DIA
        // ============================================================

        // Dor / mal-estar (não emergência)
        if (t.matches(".*\\b(dor de cabeca|dor de barriga|enjoo|nausea|tontura|cansaco|cansada|cansado|fraqueza|dor nas costas|dor no joelho|dor muscular)\\b.*")
                && !SEC_EMERGENCIA.matcher(t).find()) {
            return ok("Como sou um sistema automático, não faço avaliação médica. Para dores ou mal-estar, procure seu médico ou a UBS mais próxima. Se desejar, peça para abrir a seção de Saúde.");
        }

        // Pressão alta / diabetes
        if (t.matches(".*\\b(pressao alta|hipertensao|pressao baixa|diabetes|glicose|insulina|diabetico)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "saude"))),
                    "Para controle de pressão e diabetes, o acompanhamento regular na UBS é recomendado. A seção de Saúde foi aberta com os postos de Hortolândia.");
        }

        // Remédio / medicamento
        if (t.matches(".*\\b(remedio|medicamento|farmacia popular|remedios|posologia|tomar remedio|esqueci.{0,15}remedio)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "saude"))),
                    "Medicamentos básicos podem ser retirados com receita na UBS. Não altere doses sem orientação médica. A seção de Saúde foi aberta na tela.");
        }

        // Vacinas
        if (t.matches(".*\\b(vacina|vacinacao|gripe|covid|influenza|pneumonia|vacinar)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "saude"))),
                    "A vacinação é realizada nas UBSs de Hortolândia, de segunda a sexta-feira. A lista de serviços de Saúde foi aberta na tela.");
        }

        // Sono / dormir
        if (t.matches(".*\\b(dormir|sono|insonia|nao durmo|nao consigo dormir|dormindo mal|acordando cedo|cansado de dia)\\b.*")) {
            return ok("Como sistema automático, não presto orientação clínica. Se a dificuldade para dormir persistir, procure atendimento médico na UBS de referência.");
        }

        // Alimentação / dieta
        if (t.matches(".*\\b(comer|alimentacao|dieta|emagrecer|engordei|peso|nutricionista|frutas|verduras|agua|hidratacao)\\b.*")) {
            return ok("Para orientação nutricional adequada ao seu caso, procure agendamento com a equipe de saúde na UBS de referência em Hortolândia.");
        }

        // Exercício físico
        if (t.matches(".*\\b(exercicio|atividade fisica|caminhar|caminhar|academia|alongamento|fisioterapia|fisioterapeuta)\\b.*")
                && !SEC_LAZER.matcher(t).find()) {
            return ok("O CCMI de Hortolândia oferece atividades físicas gratuitas para pessoas com 60 anos ou mais. Peça para abrir Transporte e Lazer para consultar endereços e telefones.");
        }

        // ============================================================
        // SEGURANÇA E GOLPES
        // ============================================================

        if (t.matches(".*\\b(golpe|fraude|estelionato|enganaram|roubaram|clonaram|falso|mentira|golpista|bandido ligou|banco ligou|cartao clonado)\\b.*")) {
            return ok("Atenção: bancos não solicitam senhas por telefone ou WhatsApp. Em caso de ligação suspeita, desligue e contate o número oficial do banco. Em caso de crime, ligue 190 (Polícia Militar).");
        }

        if (t.matches(".*\\b(senha|cartao|conta bancaria|pix|transferencia|deposito)\\b.{0,30}\\b(pedir|pedindo|solicitando|enviar|entregar)\\b.*")) {
            return ok("Atenção: não forneça senhas, dados de cartão nem faça transferências a pedido de terceiros. Contate o número oficial do seu banco e, se necessário, acione a Polícia Militar pelo 190.");
        }

        // ============================================================
        // TECNOLOGIA E CELULAR
        // ============================================================

        if (t.matches(".*\\b(celular|telefone|smartphone|aplicativo|app|whatsapp|videochamada|chamada de video|internet|wifi|dados)\\b.*")
                && !SEC_EMERGENCIA.matcher(t).find()) {
            return ok("Posso auxiliar no uso deste portal (aumentar letras, ativar alto contraste, ouvir informações ou abrir seções). Informe o que precisa ajustar ou localizar.");
        }

        // ============================================================
        // TEMPO / CLIMA
        // ============================================================

        if (t.matches(".*\\b(chuva|sol|clima|tempo|temperatura|vai chover|previsao do tempo|faz calor|ta frio)\\b.*")) {
            return ok("Este assistente não consulta previsão do tempo em tempo real. Para verificar o clima em Hortolândia, utilize um aplicativo de previsão do tempo ou o buscador do celular.");
        }

        // ============================================================
        // DATAS E FERIADOS
        // ============================================================

        if (t.matches(".*\\b(feriado|folga|dia de|aniversario|natal|pascoa|carnaval|dia das maes|dia dos pais|dia do idoso)\\b.*")) {
            return ok("O Dia Nacional da Pessoa Idosa é em 1º de outubro. Para consultar o calendário oficial de feriados municipais de Hortolândia, acesse o site da Prefeitura.");
        }

        // ============================================================
        // DIREITOS DO IDOSO (conversa, não navegação)
        // ============================================================

        if (t.matches(".*\\b(estatuto.{0,15}idoso|lei.{0,15}idoso|direito.{0,15}idoso|60 anos|terceira idade|melhor idade)\\b.*")
                && !SEC_DIREITOS.matcher(t).find()) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "direitos"))),
                    "O Estatuto da Pessoa Idosa (Lei nº 10.741/2003) assegura prioridade em atendimentos e proteção legal. A seção de Direitos foi aberta na tela.");
        }

        // Aposentadoria / INSS
        if (t.matches(".*\\b(aposentadoria|inss|previdencia|pensao|beneficio|bpc|loas|auxilio)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "direitos"))),
                    "Orientações sobre BPC/LOAS e CadÚnico são oferecidas no CRAS de Hortolândia e pelo telefone 135 do INSS. A seção de Direitos foi aberta na tela.");
        }

        // ============================================================
        // LAZER E BEM-ESTAR (conversa)
        // ============================================================

        if (t.matches(".*\\b(entediado|tediosa|sozinho|sozinha|solidao|nao tenho o que fazer|tempo livre|me divertir|passatempo)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "lazer"))),
                    "O Centro de Convivência da Melhor Idade (CCMI) de Hortolândia oferece atividades gratuitas como ginástica, dança, coral e artesanato. A seção de Transporte e Lazer foi aberta.");
        }

        // ============================================================
        // TELEFONES DE EMERGÊNCIA
        // ============================================================

        if (t.matches(".*\\b(telefone|numero|contato|ligar)\\b.{0,20}\\b(samu|ambulancia)\\b.*") ||
                t.matches(".*\\b(samu|ambulancia)\\b.*\\b(telefone|numero)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O telefone do SAMU é 192 (gratuito, 24 horas). A seção de Emergência foi aberta na tela.");
        }
        if (t.matches(".*\\b(telefone|numero|contato|ligar)\\b.{0,20}\\b(policia|pm|viatura)\\b.*") ||
                t.matches(".*\\b(policia|pm)\\b.*\\b(telefone|numero)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O telefone da Polícia Militar é 190 (gratuito). A seção de Emergência foi aberta na tela.");
        }
        if (t.matches(".*\\b(bombeiro|bombeiros|fogo|incendio)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O telefone do Corpo de Bombeiros é 193 (gratuito, 24 horas). A seção de Emergência foi aberta na tela.");
        }
        if (t.matches(".*\\b(disque 100|direitos humanos|denuncia.{0,20}idoso|violencia.{0,20}idoso)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O Disque 100 é o canal gratuito de denúncias de violação de direitos. A seção de Emergência foi aberta na tela.");
        }
        if (t.matches(".*\\b(defesa civil)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O telefone da Defesa Civil de Hortolândia é 199. A seção de Emergência foi aberta na tela.");
        }
        if (t.matches(".*\\b(guarda municipal|gm|seguranca municipal)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "emergencia"))),
                    "O telefone da Guarda Municipal de Hortolândia é 153. A seção de Emergência foi aberta na tela.");
        }

        // Vaga de idoso / credencial estacionamento
        if (t.matches(".*\\b(vaga.{0,15}idoso|estacionamento.{0,15}idoso|credencial.{0,15}estacionamento|cartao.{0,15}estacionamento)\\b.*")) {
            return ok("A credencial para vaga de estacionamento reservada à pessoa idosa (a partir de 60 anos) pode ser solicitada no setor de trânsito da Prefeitura ou pelo Poupatempo.");
        }

        // Agendamento de consultas
        if (t.matches(".*\\b(agendar.{0,15}consulta|marcar.{0,15}consulta|como marco consulta|como agendo consulta)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "saude"))),
                    "O agendamento de consultas é realizado na UBS de referência em Hortolândia com cartão SUS e documento com foto. A seção de Saúde foi aberta na tela.");
        }

        // Hospital e UPAs
        if (t.matches(".*\\b(hospital|upa|pronto atendimento|urgencia)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "saude"))),
                    "Hortolândia conta com o Hospital Municipal Mário Covas e as UPAs 24h (Jd. Amanda e Jd. Rosolém). A seção de Saúde foi aberta na tela.");
        }

        // Cartão transporte / passe livre
        if (t.matches(".*\\b(cartao.{0,15}onibus|bilhete.{0,15}unico|passe livre|gratuidade.{0,15}onibus|como ter passe)\\b.*")) {
            return new Intencao(0.9, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "lazer"))),
                    "Pessoas a partir de 60 anos têm direito à gratuidade no transporte municipal em Hortolândia. A seção de Transporte e Lazer foi aberta na tela.");
        }

        // Pedido de ajuda geral (vago/ambíguo -> aciona FA01 com opções diretas)
        if (t.matches(".*\\b(o que posso pedir|opcoes)\\b.*")
                && !SEC_EMERGENCIA.matcher(t).find()) {
            return ok("Você pode pedir para abrir Saúde, Direitos, Transporte e Lazer ou Emergências, além de aumentar ou diminuir as letras e ativar o alto contraste.");
        }
        } // fim do bloco de atalhos conversacionais

        // Voltar ao início
        if (t.matches(".*\\b(inicio|pagina inicial|home|começo|voltar ao inicio)\\b.*")) {
            return new Intencao(0.95, List.of(new ChamadaTool("navegarParaSecao", Map.of("idSecao", "home"))),
                    "Voltando para a página inicial do portal.");
        }

        // Normalizar fonte
        if (t.matches(".*\\b(voltar|deixar|colocar|normalizar)\\b.{0,25}\\b(normal|padrao)\\b.*")
                || t.matches(".*\\b(fonte|letra|tamanho)\\b.{0,20}\\b(normal|padrao)\\b.*")) {
            int nivel = Math.max(-2, Math.min(4, nivelFonte));
            List<ChamadaTool> ajustes = new ArrayList<>();
            int restante = -nivel;
            while (restante != 0) {
                int passo = Math.max(-2, Math.min(2, restante));
                ajustes.add(new ChamadaTool("ajustarFonte", Map.of("delta", passo)));
                restante -= passo;
            }
            if (ajustes.isEmpty()) return ok("A fonte já está no tamanho normal.");
            return new Intencao(0.9, ajustes, "Voltando a fonte ao tamanho normal.");
        }

        // ============================================================
        // COMANDOS DO PORTAL (padrão)
        // ============================================================

        List<ChamadaTool> chamadas = new ArrayList<>();
        int acertos = 0;

        boolean negacaoAumentar = t.matches(".*\\b(nao|nunca)\\b.{0,20}\\b(aument\\w*|ampli\\w*)\\b.*");
        boolean negacaoDiminuir = t.matches(".*\\b(nao|nunca)\\b.{0,20}\\b(diminu\\w*|reduz\\w*)\\b.*");
        if (!negacaoAumentar && AUMENTAR.matcher(t).find()) {
            int delta = t.contains("pouquinho") && t.matches(".*\\b(letra|fonte|texto)\\b.*") ? 1 : 2;
            chamadas.add(new ChamadaTool("ajustarFonte", Map.of("delta", delta)));
            acertos++;
        } else if (!negacaoDiminuir && DIMINUIR.matcher(t).find()) {
            chamadas.add(new ChamadaTool("ajustarFonte", Map.of("delta", -1)));
            acertos++;
        }

        if (CONTRASTE_OFF.matcher(t).find()) {
            chamadas.add(new ChamadaTool("alterarContraste", Map.of("ativo", false)));
            acertos++;
        } else if (CONTRASTE_ON.matcher(t).find()) {
            chamadas.add(new ChamadaTool("alterarContraste", Map.of("ativo", true)));
            acertos++;
        }

        List<String> secoes = detectarSecoes(t);
        boolean ler = LER.matcher(t).find();

        if (!secoes.isEmpty()) {
            for (String secao : secoes) {
                chamadas.add(new ChamadaTool("navegarParaSecao", Map.of("idSecao", secao)));
                acertos++;
                if (ler) chamadas.add(new ChamadaTool("executarLeituraVoz", Map.of("idSecao", secao)));
            }
        } else if (ler && chamadas.isEmpty()) {
            acertos = 0;
        }

        if (acertos == 0 && (negacaoAumentar || negacaoDiminuir)) {
            return ok("Tudo bem, mantive o tamanho das letras como está.");
        }

        double confianca = acertos > 0 ? 0.9 : 0.4;
        String mensagem = acertos > 0
                ? (!secoes.isEmpty() ? MENSAGEM_SEC.getOrDefault(secoes.get(0), "Pronto. Ação realizada.") : "Pronto. Ação realizada.")
                : "Não entendi com certeza o que você precisa. Escolha uma das opções abaixo:";

        return new Intencao(confianca, chamadas, mensagem);
    }

    private static Intencao ok(String msg) {
        return new Intencao(0.9, List.of(), msg);
    }

    private static String saudacaoHoraria() {
        int hora = java.time.LocalTime.now().getHour();
        if (hora < 12) return "Bom dia";
        if (hora < 18) return "Boa tarde";
        return "Boa noite";
    }

    private static List<String> detectarSecoes(String t) {
        List<String> resultado = new ArrayList<>();
        if (SEC_EMERGENCIA.matcher(t).find()) resultado.add("emergencia");
        if (SEC_LAZER.matcher(t).find()) resultado.add("lazer");
        if (SEC_SAUDE.matcher(t).find()) resultado.add("saude");
        if (SEC_DIREITOS.matcher(t).find()) resultado.add("direitos");
        if (resultado.isEmpty() && SEC_BUSCA.matcher(t).find()) resultado.add("busca");
        return resultado;
    }

    static String normalizar(String s) {
        String semAcento = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        String limpo = semAcento.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        // Reduz letras repetidas 3+ vezes para 1 (ex: "poooosto" -> "posto", "ajudaaa" -> "ajuda")
        limpo = limpo.replaceAll("([a-z])\\1{2,}", "$1");

        // Normalização fonética e correção de erros comuns de digitação de idosos
        limpo = (" " + limpo + " ")
                .replaceAll("\\bnum\\s+to\\b", "nao estou")
                .replaceAll("\\bnao\\s+to\\b", "nao estou")
                .replaceAll("\\bta\\b", "esta")
                .replaceAll("\\bto\\b", "estou")
                .replaceAll("\\bmt[o]?\\b", "muito")
                .replaceAll("\\bqr[o]?\\b", "quero")
                .replaceAll("\\bvr\\b", "ver")
                .replaceAll("\\bpq\\b", "porque")
                .replaceAll("\\b(kd|cade)\\b", "onde esta")
                .replaceAll("\\bfika\\b", "fica")
                .replaceAll("\\b(possto|postu|psto)\\b", "posto")
                .replaceAll("\\b(onbus|onibs|omibus)\\b", "onibus")
                .replaceAll("\\b(remedyo|remedo)\\b", "remedio")
                .replaceAll("\\b(vassina|vacinaa)\\b", "vacina")
                .replaceAll("\\b(direitu|direto)\\b", "direito")
                .replaceAll("\\bsocoro\\b", "socorro")
                .replaceAll("\\bpolica\\b", "policia")
                .replaceAll("\\bbombero\\b", "bombeiro")
                .replaceAll("\\bhospitau\\b", "hospital")
                .replaceAll("\\bajuda\\s+eu\\b", "me ajuda")
                .replaceAll("\\b(faso|fasso)\\b", "faco");

        return limpo.replaceAll("\\s+", " ").trim();
    }
}
