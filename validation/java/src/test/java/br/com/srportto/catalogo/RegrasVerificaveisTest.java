package br.com.srportto.catalogo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Garante a anatomia das regras verificáveis citadas em code review (skill adr-padroes-java,
 * references/anatomia-regra.md): ID bem formado e único, colunas fixas, nível coerente com a severidade
 * e nenhuma citação de ID sem definição.
 */
class RegrasVerificaveisTest {

    /** Prefixos dos 16 assuntos de ADR de padrão (mapa da skill adr-padroes-java). */
    static final Set<String> PREFIXOS = Set.of("QCJ", "CFG", "EST", "ERR", "MSG", "CCH", "RES", "CON", "JVM",
            "DAD", "AWS", "OBS", "SEG", "TST", "CRG", "CUS");

    /** Cabeçalho obrigatório de toda tabela "Regras verificáveis". */
    static final List<String> COLUNAS = List.of("ID", "Regra", "Nível", "Severidade", "Ajustável", "Como detectar",
            "Não é violação", "Prova");

    /** Registro inicial da fase 0 (design da change fundacao-adrs-padrao-java, D4). */
    private static final List<String> REGISTRO_INICIAL = List.of(
            "QCJ-OPT-01", "ERR-CAU-01", "QCJ-REC-01",
            "ERR-HTTP-01", "ERR-HTTP-02", "EST-DTO-01",
            "QCJ-IMU-01", "QCJ-STR-01", "QCJ-NOM-01", "QCJ-CPX-01", "QCJ-HEU-01", "QCJ-LSP-01", "QCJ-DRY-01",
            "TST-CAS-01", "TST-EVD-01", "TST-EVD-02",
            "RES-FIL-01", "RES-ESP-01", "RES-RTY-01", "MSG-ACK-01", "RES-IDP-01", "RES-FBK-01", "CON-PRM-01",
            "CCH-FAL-01", "RES-LIM-01", "JVM-PRB-01", "OBS-CRD-01", "MSG-SQS-01", "ERR-MSG-01", "MSG-VOO-01",
            "OBS-LOG-01", "OBS-LOG-02", "OBS-LOG-03", "EST-CAM-01", "EST-DEP-01", "EST-PRT-01");

    /** Fase 1, grupo 1 — código e estrutura (design da change adrs-fase1-codigo-estrutura, D3). */
    private static final List<String> REGISTRO_FASE1_GRUPO1 = List.of(
            "QCJ-SWT-01", "QCJ-IMU-02", "QCJ-PRV-01", "QCJ-ENT-01", "QCJ-TIP-01", "QCJ-VAR-01", "QCJ-PAD-01",
            "ERR-EXC-01", "ERR-CAT-01", "ERR-VAL-01", "ERR-HTTP-03",
            "EST-DTO-02", "EST-TRX-01", "EST-PRT-02",
            "TST-SLP-01", "TST-INT-01", "TST-EVD-03", "TST-MCK-01", "TST-ARQ-01",
            "RES-PAG-01");

    /** Fase 1, grupo 1b — fluxo e mensageria (design da change adrs-fase1-fluxo-mensageria, D2). */
    private static final List<String> REGISTRO_FASE1_GRUPO1B = List.of(
            "MSG-DSC-01", "MSG-KAF-01", "MSG-KAF-02", "MSG-KAF-03", "MSG-SQS-02", "MSG-OUT-01", "MSG-OUT-02",
            "MSG-RPL-01",
            "RES-DLN-01", "RES-INT-01", "RES-TMO-01", "RES-CBK-01", "RES-BLK-01", "RES-EVL-01", "RES-QTA-01",
            "CON-VTH-01", "CON-TLS-01", "CON-SHD-01",
            "CCH-TTL-01", "CCH-SER-01", "CCH-ENT-01", "CCH-STM-01", "CCH-SRC-01", "CCH-ENB-01");

    /** Fase 1, grupo 1c — dados e plataforma (design da change adrs-fase1-dados-plataforma, D2). */
    private static final List<String> REGISTRO_FASE1_GRUPO1C = List.of(
            "DAD-NMU-01", "DAD-EAG-01", "DAD-PAG-01", "DAD-TRX-01", "DAD-UNQ-01", "DAD-LCK-01", "DAD-RPL-01",
            "DAD-MIG-01", "DAD-POL-01", "DAD-IDX-01",
            "OBS-MET-01", "OBS-LOG-04", "OBS-TRC-01", "OBS-ALR-01",
            "SEG-SQL-01", "SEG-SEN-01", "SEG-SEC-01", "SEG-COR-01", "SEG-CSR-01", "SEG-HDR-01", "SEG-JWT-01",
            "SEG-SSR-01", "SEG-ACL-01", "SEG-DSR-01", "SEG-DEP-01",
            "JVM-MEM-01", "JVM-IMG-01", "JVM-IMG-02", "JVM-TAG-01", "JVM-SHD-01", "JVM-PRB-02", "JVM-PRB-03",
            "JVM-RES-01",
            "AWS-IAM-01", "AWS-ENC-01", "AWS-S3-01", "AWS-TAG-01");

    /** Fase 2 — configuração e segredos (design da change fase2-configuracao-segredos, D2). */
    private static final List<String> REGISTRO_FASE2_CFG = List.of(
            "CFG-DEF-01", "CFG-PRF-01", "CFG-LOC-01", "CFG-PRP-01", "CFG-IMP-01", "CFG-ACT-01");
    private static final List<String> REGISTRO_FASE2_CRG = List.of(
            "CRG-GER-01", "CRG-PCT-01", "CRG-WRM-01", "CRG-SLO-01", "CRG-PER-01", "CRG-BND-01", "CRG-REG-01");
    /** Fase 2 — redução de custo (design da change fase2-reducao-custo, D2). */
    private static final List<String> REGISTRO_FASE2_CUS = List.of(
            "CUS-RET-01", "CUS-LIF-01", "CUS-ESC-01", "CUS-NAT-01", "CUS-RSZ-01", "CUS-EBS-01", "CUS-NPR-01");
    /** Fase 2 — mensageria SNS (design da change fase2-mensageria-sns, D2). */
    private static final List<String> REGISTRO_FASE2_SNS = List.of(
            "MSG-SNS-01", "MSG-SNS-02", "MSG-SNS-03", "MSG-SNS-04", "MSG-SNS-05", "MSG-SNS-06");
    /** Fase 2 — DynamoDB (design da change fase2-dynamodb-java, D2). */
    private static final List<String> REGISTRO_FASE2_DDB = List.of(
            "DAD-DDB-01", "DAD-DDB-02", "DAD-DDB-03", "DAD-DDB-04", "DAD-DDB-05", "DAD-DDB-06", "DAD-DDB-07");
    /** Fase 2 — AWS de rede (design da change fase2-aws-rede, D2). */
    private static final List<String> REGISTRO_FASE2_AWS = List.of(
            "AWS-NET-01", "AWS-NET-02", "AWS-NET-03", "AWS-NET-04", "AWS-NET-05", "AWS-NET-06", "AWS-OWN-01");
    /** Fase 2 — runtime JVM em container (design da change fase2-runtime-jvm, D2). */
    private static final List<String> REGISTRO_FASE2_JVM = List.of(
            "JVM-GC-01", "JVM-CPU-01", "JVM-OOM-01", "JVM-OOM-02", "JVM-SIG-01", "JVM-STA-01");

    /** Único lugar onde uma regra pode ser definida (design D1 da change adrs-fase1-codigo-estrutura). */
    static final String REGISTRO = "skills/revisao-de-codigo-java/references/";

    /** Qualquer token com forma de ID; o prefixo é conferido à parte para apontar prefixo desconhecido. */
    private static final Pattern FORMA_ID = Pattern.compile("\\b([A-Z]{3})-([A-Z0-9]{2,4})-(\\d{2})\\b");
    private static final Pattern ID_CITADO = Pattern.compile(
            "\\b(?:" + String.join("|", PREFIXOS) + ")-[A-Z0-9]{2,4}-\\d{2}\\b");
    private static final Pattern CELULA_ID = Pattern.compile("^`([A-Z]{3}-[A-Z0-9]{2,4}-\\d{2})`$");
    private static final Pattern SEPARADOR_CELULA = Pattern.compile("(?<!\\\\)\\|");

    record Definicao(String id, String arquivo, List<String> celulas) {}

    @DisplayName("RegrasVerificaveis: tabelas seguem as colunas fixas e cada linha define um ID válido")
    @Test void tabelasDevemSeguirAnatomia() {
        var erros = new ArrayList<String>();
        definicoes(erros);
        assertTrue(erros.isEmpty(), () -> String.join("\n", erros));
    }

    @DisplayName("RegrasVerificaveis: IDs são únicos e usam prefixo registrado")
    @Test void idsDevemSerUnicosComPrefixoRegistrado() {
        var erros = new ArrayList<String>();
        var vistos = new LinkedHashMap<String, String>();
        for (Definicao d : definicoes(new ArrayList<>())) {
            var forma = FORMA_ID.matcher(d.id());
            if (!forma.matches() || !PREFIXOS.contains(forma.group(1))) {
                erros.add(d.arquivo() + " → prefixo não registrado: " + d.id());
            }
            String anterior = vistos.putIfAbsent(d.id(), d.arquivo());
            if (anterior != null) erros.add("ID duplicado " + d.id() + ": " + anterior + " e " + d.arquivo());
        }
        assertTrue(erros.isEmpty(), () -> String.join("\n", erros));
    }

    @DisplayName("RegrasVerificaveis: nível normativo deriva da severidade base e ajustável é sim ou não")
    @Test void nivelDeveDerivarDaSeveridade() {
        var erros = new ArrayList<String>();
        for (Definicao d : definicoes(new ArrayList<>())) {
            String nivel = limpar(d.celulas().get(2));
            String severidade = limpar(d.celulas().get(3));
            String ajustavel = limpar(d.celulas().get(4));
            Set<String> permitidos = severidade.startsWith("Crítico") ? Set.of("DEVE", "NÃO DEVE")
                    : severidade.startsWith("Importante") ? Set.of("DEVERIA", "NÃO DEVERIA")
                    : severidade.startsWith("Menor") ? Set.of("RECOMENDADO")
                    : Set.of();
            if (permitidos.isEmpty()) erros.add(d.id() + " → severidade base inválida: " + severidade);
            else if (!permitidos.contains(nivel)) erros.add(d.id() + " → nível '" + nivel + "' incoerente com " + severidade);
            if (!Set.of("sim", "não").contains(ajustavel)) erros.add(d.id() + " → ajustável inválido: " + ajustavel);
            for (int i = 5; i < COLUNAS.size(); i++) {
                if (limpar(d.celulas().get(i)).isEmpty()) erros.add(d.id() + " → coluna vazia: " + COLUNAS.get(i));
            }
        }
        assertTrue(erros.isEmpty(), () -> String.join("\n", erros));
    }

    @DisplayName("RegrasVerificaveis: regras são definidas só nos checklists de revisao-de-codigo-java")
    @Test void definicoesDevemFicarNoRegistro() {
        var erros = new ArrayList<String>();
        for (Definicao d : definicoes(new ArrayList<>())) {
            if (!d.arquivo().startsWith(REGISTRO)) {
                erros.add(d.arquivo() + " → define " + d.id() + " fora de " + REGISTRO + " (a skill dona só cita o ID)");
            }
        }
        assertTrue(erros.isEmpty(), () -> String.join("\n", erros));
    }

    @DisplayName("RegrasVerificaveis: todo ID citado tem definição e os registros estão completos")
    @Test void citacoesDevemTerDefinicao() {
        Set<String> definidos = new HashSet<>();
        definicoes(new ArrayList<>()).forEach(d -> definidos.add(d.id()));
        var erros = new ArrayList<String>();
        for (String id : REGISTRO_INICIAL) {
            if (!definidos.contains(id)) erros.add("registro inicial sem definição: " + id);
        }
        for (String id : REGISTRO_FASE1_GRUPO1) {
            if (!definidos.contains(id)) erros.add("registro da fase 1 (grupo 1) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE1_GRUPO1B) {
            if (!definidos.contains(id)) erros.add("registro da fase 1 (grupo 1b) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE1_GRUPO1C) {
            if (!definidos.contains(id)) erros.add("registro da fase 1 (grupo 1c) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_CFG) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (CFG) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_CRG) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (CRG) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_CUS) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (CUS) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_SNS) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (SNS) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_DDB) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (DDB) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_AWS) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (AWS de rede) sem definição: " + id);
        }
        for (String id : REGISTRO_FASE2_JVM) {
            if (!definidos.contains(id)) erros.add("registro da fase 2 (JVM de runtime) sem definição: " + id);
        }
        for (Path arquivo : arquivosVarridos()) {
            var m = ID_CITADO.matcher(Catalogo.ler(arquivo));
            while (m.find()) {
                if (!definidos.contains(m.group())) erros.add(Catalogo.relativo(arquivo) + " → ID órfão: " + m.group());
            }
        }
        assertTrue(erros.isEmpty(), () -> String.join("\n", erros));
    }

    /** Markdown da trilha mais os comandos (o README já está na trilha). */
    static List<Path> arquivosVarridos() {
        var arquivos = new ArrayList<>(Catalogo.markdownDaTrilha());
        try (Stream<Path> comandos = Files.walk(Catalogo.RAIZ.resolve("commands"))) {
            comandos.filter(p -> p.toString().endsWith(".md")).sorted().forEach(arquivos::add);
        } catch (IOException erro) {
            throw new UncheckedIOException(erro);
        }
        return arquivos;
    }

    /**
     * Lê as tabelas cujo cabeçalho começa por "| ID | Regra |" sob um título que contém "Regras verificáveis"
     * (fora de blocos de código). Tabelas-resumo sob outros títulos (ex.: a Decisão de uma ADR) só citam IDs.
     * Cabeçalho com colunas diferentes de {@link #COLUNAS} e linha sem ID na primeira célula vão para {@code erros}.
     */
    static List<Definicao> definicoes(List<String> erros) {
        var definicoes = new ArrayList<Definicao>();
        for (Path arquivo : arquivosVarridos()) {
            String relativo = Catalogo.relativo(arquivo);
            List<String> linhas = Catalogo.semBlocos(Catalogo.ler(arquivo)).lines().toList();
            boolean secaoDeRegras = false;
            for (int i = 0; i < linhas.size(); i++) {
                if (linhas.get(i).startsWith("#")) secaoDeRegras = linhas.get(i).contains("Regras verificáveis");
                if (!secaoDeRegras) continue;
                List<String> cabecalho = celulas(linhas.get(i));
                if (cabecalho.size() < 2 || !cabecalho.get(0).equals("ID") || !cabecalho.get(1).equals("Regra")) continue;
                if (!cabecalho.equals(COLUNAS)) {
                    erros.add(relativo + " → cabeçalho fora da anatomia: " + cabecalho);
                    continue;
                }
                int j = i + 2; // pula a linha separadora |---|
                for (; j < linhas.size() && linhas.get(j).trim().startsWith("|"); j++) {
                    List<String> celulas = celulas(linhas.get(j));
                    var id = CELULA_ID.matcher(celulas.isEmpty() ? "" : celulas.get(0));
                    if (celulas.size() != COLUNAS.size() || !id.matches()) {
                        erros.add(relativo + " → linha de regra malformada: " + linhas.get(j));
                        continue;
                    }
                    definicoes.add(new Definicao(id.group(1), relativo, celulas));
                }
                i = j - 1; // a linha j (fim da tabela) pode ser um título: o laço precisa reavaliá-la
            }
        }
        return definicoes;
    }

    private static List<String> celulas(String linha) {
        String t = linha.trim();
        if (!t.startsWith("|") || !t.endsWith("|")) return List.of();
        String[] partes = SEPARADOR_CELULA.split(t.substring(1, t.length() - 1), -1);
        var celulas = new ArrayList<String>();
        for (String parte : partes) celulas.add(parte.trim());
        return celulas;
    }

    /** Remove ênfase Markdown para comparar o valor da célula. */
    private static String limpar(String celula) {
        return celula.replace("**", "").trim();
    }
}
