package br.com.aaf.base.base;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.http.HttpEntity;
import org.apache.http.NameValuePair;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.aaf.base.comunicadores.IntegradorRest;
import br.com.aaf.base.whats.model.MensagemTemplateWhats;
import br.com.aaf.base.whats.model.Parametro;

public class EnviadorWhats {

	static ObjectMapper mapper = new ObjectMapper();

	public static boolean enviarWhats(String nomeTemplate, String telefone, List<Parametro> parametros) {
		System.out.println("Enviando Mensagem de whats para " + telefone);
		try {

			IntegradorRest.aceptallSSL();
			CloseableHttpClient httpclient = IntegradorRest.getHttpCliente();
			// PARAMETROS
			ArrayList<NameValuePair> postParameters = new ArrayList<NameValuePair>();
			postParameters.add(new BasicNameValuePair("whatsappNumber", normalizarTelefoneParaWhats(telefone)));

			URIBuilder uriBuilder = new URIBuilder(Constantes.URL + Constantes.postEnviarMensagemPorTemplate);
			uriBuilder.addParameters(postParameters);

			HttpPost httppost = new HttpPost(uriBuilder.build());

			httppost.setHeader("Content-Type", "application/json");
			httppost.setHeader("Authorization", Constantes.TOKEN);

			// BODY POST
			MensagemTemplateWhats mensagem = new MensagemTemplateWhats();
			mensagem.setTemplate_name(nomeTemplate);
			mensagem.setParameters(parametros);

			String jsonString = mapper.writeValueAsString(mensagem);

			HttpEntity stringEntity = new StringEntity(jsonString, ContentType.APPLICATION_JSON);
			httppost.setEntity(stringEntity);
			CloseableHttpResponse response;
			response = httpclient.execute(httppost);

			System.out.println(response.getStatusLine().getStatusCode());
			String jsonRetorno = EntityUtils.toString(response.getEntity(), "UTF-8");
			System.out.println(jsonRetorno);
			RetornoEnvioWhats retorno = mapper.readValue(jsonRetorno, RetornoEnvioWhats.class);

			// Wati às vezes retorna validWhatsAppNumber=false mesmo quando a mensagem chega de
			// verdade (falso negativo já observado antes) — por isso NÃO bloqueia o envio nem
			// marca como falha, só avisa pra checagem manual. Ver conversa 10/ago/2026: achado
			// real em produção, telefone "5548996819108" (contato UNCONFIRMED no Wati) marcado
			// como enviado com sucesso mesmo com validWhatsAppNumber=false.
			if (!retorno.isValidWhatsAppNumber()) {
				System.out.println("⚠️ AVISO: Wati retornou validWhatsAppNumber=false para " + telefone
						+ " — mensagem foi marcada como enviada, mas confira manualmente se chegou.");
			}

			if (response.getStatusLine().getStatusCode() >= 200 && response.getStatusLine().getStatusCode() < 300) {
				return true;
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (URISyntaxException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		return false;
	}

	/**
	 * Envia texto livre (sessão de atendimento já aberta, não precisa de
	 * template aprovado) usando o telefone EXATAMENTE como veio da Wati -
	 * normalizarTelefoneParaWhats foi feito pra telefone "cru" do nosso
	 * sistema e quebra identificadores que a própria Wati já devolveu certos
	 * (ver AtualizadorConversasWhatsAppFavo no Escolar pro mesmo problema).
	 */
	public static boolean enviarMensagemLivre(String telefoneWati, String texto) {
		HttpURLConnection conn = null;
		try {
			String numero = telefoneWati.replaceAll("[^0-9]", "");
			// a Wati exige messageText como parametro de URL, não no corpo JSON -
			// mandando no corpo ela responde HTTP 200 com result:false "message
			// text can not be empty" e a mensagem NAO sai (confirmado testando
			// direto na API em 09/12/2026)
			String textoCodificado = java.net.URLEncoder.encode(texto, "UTF-8");
			String url = Constantes.URL + Constantes.postEnviarSessionMessage + numero
					+ "?whatsappNumber=" + numero + "&messageText=" + textoCodificado;
			conn = (HttpURLConnection) new URL(url).openConnection();
			conn.setRequestMethod("POST");
			conn.setRequestProperty("Authorization", Constantes.TOKEN);
			conn.setRequestProperty("Content-Type", "application/json");
			conn.setDoOutput(true);
			conn.setConnectTimeout(10000);
			conn.setReadTimeout(15000);
			try (OutputStream os = conn.getOutputStream()) {
				os.write("{}".getBytes(StandardCharsets.UTF_8));
			}

			int status = conn.getResponseCode();
			InputStream respStream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
			String corpo = "";
			if (respStream != null) {
				try (BufferedReader reader = new BufferedReader(new InputStreamReader(respStream, StandardCharsets.UTF_8))) {
					StringBuilder sb = new StringBuilder();
					String linha;
					while ((linha = reader.readLine()) != null) {
						sb.append(linha);
					}
					corpo = sb.toString();
				}
			}
			// a Wati sempre devolve HTTP 200, mesmo quando rejeita o envio -
			// o único jeito confiável de saber se enviou de verdade é olhar o
			// corpo da resposta (result:"success"/ok:true em caso de sucesso)
			boolean sucesso = status >= 200 && status < 300
					&& (corpo.contains("\"result\":\"success\"") || corpo.contains("\"ok\":true"));
			if (!sucesso) {
				System.out.println("enviarMensagemLivre falhou pra " + telefoneWati + ": HTTP " + status + " - " + corpo);
			}
			return sucesso;
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
		}
	}

	public static boolean enviarWhats(String nomeTemplate, List<String> telefones, List<Parametro> parametros) {
		for (String telefone : telefones) {
			enviarWhats(nomeTemplate, telefone, parametros);
		}
		return true;
	}

	private static String normalizarTelefoneParaWhats(String telefone) {
		if (telefone == null) {
			return "";
		}

		telefone = telefone.replace(" ", "");
		telefone = telefone.replace("-", "");
		telefone = telefone.replace(".", "");
		telefone = telefone.replace("(", "");
		telefone = telefone.replace(")", "");

		if(telefone.length() < 8){
			return "";
		}
		
		int tamanhoNumero = telefone.length();
		int primeironumero = Integer.valueOf(String.valueOf(telefone.charAt(0)));
		int terceironumero = Integer.valueOf(String.valueOf(telefone.charAt(2)));
		int quartonumero = Integer.valueOf(String.valueOf(telefone.charAt(3)));
		String tresPrimeiros = telefone.substring(0, 3);
		String doisPrimeiros = telefone.substring(0, 2);
		
		
		switch (tamanhoNumero) {
		case 8:
			
			// telefone fixo
			if (primeironumero != 7 && primeironumero != 8 && primeironumero != 9) {
				return "";
			} else {
				return telefone = "55489" + telefone;
			}

		case 9:
			return telefone = "5548" + telefone;

		case 10:
			
			
			// telefone fixo com dd de 2 numeros
			if ((terceironumero != 7 || terceironumero != 8 || terceironumero != 9)) {
				return "";
			}else{
				String dd = telefone.substring(0, 2);
				String foneFInal = "55" + dd + "9" + telefone.substring(2);

				return foneFInal;
			}

		case 11 :
			if(tresPrimeiros.equalsIgnoreCase("048")){
			
				if ( (quartonumero == 8	|| quartonumero == 9	|| quartonumero == 7)) {
					return "55489" + telefone.substring(4);
				}else{
					return "";
				}
				
			}else{
				return telefone = "55" + telefone;
			}
			
		case 12 :
			return "55"+telefone.substring(1);
						
		case 13 :
			return telefone;
		
			
		default:
			return "";
		}
		


	}

}
