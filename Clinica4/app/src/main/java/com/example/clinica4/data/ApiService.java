package com.example.clinica4.data;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class ApiService {

    public interface CepCallback {
        void onSuccess(String logradouro, String bairro, String cidade, String uf);
        void onError(String mensagem);
    }

    public static void buscarCep(String cep, CepCallback callback) {

        new Thread(() -> {

            try {

                URL url = new URL("https://viacep.com.br/ws/" + cep + "/json/");

                HttpURLConnection conexao =
                        (HttpURLConnection) url.openConnection();

                conexao.setRequestMethod("GET");

                BufferedReader leitor =
                        new BufferedReader(
                                new InputStreamReader(conexao.getInputStream())
                        );

                StringBuilder resposta = new StringBuilder();

                String linha;

                while ((linha = leitor.readLine()) != null) {
                    resposta.append(linha);
                }

                leitor.close();

                JSONObject json = new JSONObject(resposta.toString());

                if (json.has("erro")) {
                    callback.onError("CEP não encontrado");
                    return;
                }

                String logradouro = json.getString("logradouro");
                String bairro = json.getString("bairro");
                String cidade = json.getString("localidade");
                String uf = json.getString("uf");

                callback.onSuccess(logradouro, bairro, cidade, uf);

            } catch (Exception e) {

                callback.onError("Erro ao buscar CEP");

            }

        }).start();
    }

    public static boolean validarCpf(String cpf) {

        cpf = cpf.replaceAll("[^0-9]", "");

        if (cpf.length() != 11) {
            return false;
        }

        // elimina CPFs inválidos conhecidos
        if (cpf.matches("(\\d)\\1{10}")) {
            return false;
        }

        try {

            int soma = 0;
            int resto;

            // Primeiro dígito
            for (int i = 1; i <= 9; i++) {
                soma += Integer.parseInt(cpf.substring(i - 1, i)) * (11 - i);
            }

            resto = (soma * 10) % 11;

            if (resto == 10 || resto == 11) {
                resto = 0;
            }

            if (resto != Integer.parseInt(cpf.substring(9, 10))) {
                return false;
            }

            soma = 0;

            // Segundo dígito
            for (int i = 1; i <= 10; i++) {
                soma += Integer.parseInt(cpf.substring(i - 1, i)) * (12 - i);
            }

            resto = (soma * 10) % 11;

            if (resto == 10 || resto == 11) {
                resto = 0;
            }

            return resto == Integer.parseInt(cpf.substring(10, 11));

        } catch (Exception e) {

            return false;

        }
    }
}