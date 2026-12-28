import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConsumoLavadora {
    private static final String[] MESES = {
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    };
    private static final String TARIFA_PADRAO = "0,94461";
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static String modelo;
    private static String estilo;

    public static void main(String[] args) throws IOException {
        modelo = Files.readString(Path.of("web", "index.html"), StandardCharsets.UTF_8);
        estilo = Files.readString(Path.of("web", "style.css"), StandardCharsets.UTF_8);
        int porta = Integer.parseInt(lerVariavel("PORT", "8080"));
        String host = lerVariavel("HOST", "127.0.0.1");

        HttpServer servidor = HttpServer.create(new InetSocketAddress(host, porta), 0);
        servidor.createContext("/style.css", ConsumoLavadora::atenderEstilo);
        servidor.createContext("/", ConsumoLavadora::atender);
        servidor.start();

        System.out.println("Consumo da Lavadora - servidor em http://" + host + ":" + porta);
        System.out.println("Pressione Ctrl+C para encerrar.");
    }

    private static String lerVariavel(String nome, String padrao) {
        String valor = System.getenv(nome);
        return (valor == null || valor.isBlank()) ? padrao : valor.strip();
    }

    private static void atenderEstilo(HttpExchange troca) throws IOException {
        if (!troca.getRequestURI().getPath().equals("/style.css")) {
            responder(troca, 404, "text/plain", "Não encontrado");
            return;
        }
        String metodo = troca.getRequestMethod();
        if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            troca.getResponseHeaders().set("Allow", "GET, HEAD");
            responder(troca, 405, "text/plain", "Método não permitido");
            return;
        }
        responder(troca, 200, "text/css", estilo);
    }

    private static void atender(HttpExchange troca) throws IOException {
        if (!troca.getRequestURI().getPath().equals("/")) {
            responder(troca, 404, "text/plain", "Não encontrado");
            return;
        }
        Map<String, String> dados = new HashMap<>();
        String resultado = "";
        String erro = "";
        int status = 200;
        String metodo = troca.getRequestMethod();

        if (metodo.equals("POST")) {
            try {
                byte[] corpo = troca.getRequestBody().readNBytes(16_385);
                if (corpo.length > 16_384) throw new IllegalArgumentException("Formulário muito grande.");
                dados = lerFormulario(new String(corpo, StandardCharsets.UTF_8));
                resultado = calcular(dados);
            } catch (IllegalArgumentException e) {
                erro = "<p class=\"erro\" role=\"alert\">" + escapar(e.getMessage()) + "</p>";
                status = 400;
            }
        } else if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            troca.getResponseHeaders().set("Allow", "GET, HEAD, POST");
            responder(troca, 405, "text/plain", "Método não permitido");
            return;
        }

        StringBuilder campos = new StringBuilder();
        for (int i = 0; i < MESES.length; i++) {
            String id = "mes" + i;
            campos.append("<label for=\"").append(id).append("\">")
                .append(MESES[i]).append("<input id=\"").append(id)
                .append("\" name=\"").append(id)
                .append("\" inputmode=\"decimal\" maxlength=\"16\" placeholder=\"0,0\" required value=\"")
                .append(escapar(dados.getOrDefault(id, ""))).append("\"></label>");
        }

        String pagina = modelo.formatted(
            escapar(dados.getOrDefault("nome", "")),
            escapar(dados.getOrDefault("tarifa", TARIFA_PADRAO)),
            campos, erro, resultado);
        responder(troca, status, "text/html", pagina);
    }

    // Valida os dados, soma o consumo e compara os meses.
    private static String calcular(Map<String, String> dados) {
        String nome = dados.getOrDefault("nome", "").strip();
        if (nome.isEmpty() || nome.length() > 100)
            throw new IllegalArgumentException("Informe o nome do aluno (até 100 caracteres).");

        BigDecimal tarifa = decimal(dados.get("tarifa"), "tarifa");
        List<BigDecimal> consumos = new ArrayList<>();
        for (int i = 0; i < MESES.length; i++)
            consumos.add(decimal(dados.get("mes" + i), MESES[i]));

        BigDecimal total = consumos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maior = Collections.max(consumos);
        BigDecimal menor = Collections.min(consumos);
        BigDecimal custo = total.multiply(tarifa).setScale(2, RoundingMode.HALF_UP);

        return """
            <section class="resultado" aria-labelledby="titulo-resultado">
              <h2 id="titulo-resultado">Resultado anual</h2>
              <p class="aluno">%s</p>
              <div class="totais">
                <div><span>Consumo total</span><strong>%s <small>kWh</small></strong></div>
                <div><span>Gasto estimado</span><strong>%s</strong></div>
              </div>
              <div class="extremos">
                <div><span>Maior consumo</span><b>%s</b><p>%s kWh</p></div>
                <div><span>Menor consumo</span><b>%s</b><p>%s kWh</p></div>
              </div>
              <p class="nota">Estimativa com tarifa única de R$ %s/kWh. Tributos, bandeiras e iluminação pública não incluídos.</p>
            </section>
            """.formatted(escapar(nome), numero(total),
                NumberFormat.getCurrencyInstance(BRASIL).format(custo),
                mesesComValor(consumos, maior), numero(maior),
                mesesComValor(consumos, menor), numero(menor), numero(tarifa));
    }

    private static String mesesComValor(List<BigDecimal> consumos, BigDecimal valor) {
        List<String> encontrados = new ArrayList<>();
        for (int i = 0; i < consumos.size(); i++)
            if (consumos.get(i).compareTo(valor) == 0) encontrados.add(MESES[i]);
        return String.join(", ", encontrados);
    }

    private static BigDecimal decimal(String texto, String campo) {
        String valor = texto == null ? "" : texto.strip();
        if (valor.length() > 16 || !valor.matches("[0-9]+([,.][0-9]+)?"))
            throw new IllegalArgumentException("Informe um número não negativo em " + campo + ".");
        return new BigDecimal(valor.replace(',', '.'));
    }

    private static String numero(BigDecimal valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(BRASIL);
        formato.setMaximumFractionDigits(16);
        return formato.format(valor.stripTrailingZeros());
    }

    private static Map<String, String> lerFormulario(String corpo) {
        Map<String, String> dados = new HashMap<>();
        for (String par : corpo.split("&")) {
            String[] partes = par.split("=", 2);
            dados.put(URLDecoder.decode(partes[0], StandardCharsets.UTF_8),
                partes.length == 2 ? URLDecoder.decode(partes[1], StandardCharsets.UTF_8) : "");
        }
        return dados;
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static void responder(HttpExchange troca, int status, String tipo, String texto)
            throws IOException {
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", tipo + "; charset=UTF-8");
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        troca.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        if (troca.getRequestMethod().equals("HEAD")) {
            troca.sendResponseHeaders(status, -1);
            troca.close();
            return;
        }
        troca.sendResponseHeaders(status, bytes.length);
        try (var saida = troca.getResponseBody()) {
            saida.write(bytes);
        }
    }
}
