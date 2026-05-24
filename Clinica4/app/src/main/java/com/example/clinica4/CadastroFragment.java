package com.example.clinica4;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.example.clinica4.data.ApiService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.clinica4.databinding.FragmentCadastroBinding;

import java.util.HashMap;
import java.util.Map;

public class CadastroFragment extends Fragment {
    private FragmentCadastroBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCadastroBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        binding.cep.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String cep = binding.cep.getText().toString().trim();
                if (cep.length() >= 8) {
                    buscarCep(cep);
                }
            }
        });

        binding.btnCriarConta.setOnClickListener(v -> {
            String nome = binding.nomeCompleto.getText().toString().trim();
            String cpf = binding.cpf.getText().toString().trim();
            String cep = binding.cep.getText().toString().trim();
            String convenio = binding.convenio.getText().toString().trim();
            String autorizacao = binding.autorizacaoConvenio.getText().toString().trim();
            String email = binding.emailCadastro.getText().toString().trim();
            String senha = binding.senhaCadastro.getText().toString().trim();
            String confirmar = binding.confirmarSenha.getText().toString().trim();

            if (!validarCampos(nome, cpf, cep, email, senha, confirmar)) return;

            cadastrarUsuario(view, nome, cpf, cep, convenio, autorizacao, email, senha);
        });

        binding.txtJaTenhoConta.setOnClickListener(v ->
                Navigation.findNavController(view).navigateUp()
        );
    }
    private void buscarCep(String cep) {

        binding.cep.setError(null);

        ApiService.buscarCep(cep, new ApiService.CepCallback() {

            @Override
            public void onSuccess(String logradouro,
                                  String bairro,
                                  String cidade,
                                  String uf) {

                requireActivity().runOnUiThread(() -> {

                    binding.logradouro.setText(logradouro);
                    binding.bairro.setText(bairro);
                    binding.cidade.setText(cidade);
                    binding.uf.setText(uf);

                });
            }

            @Override
            public void onError(String mensagem) {

                requireActivity().runOnUiThread(() ->
                        binding.cep.setError(mensagem)
                );
            }
        });
    }
    private boolean validarCampos(String nome, String cpf, String cep,
                                  String email, String senha, String confirmar) {
        if (nome.isEmpty()) {
            binding.nomeCompleto.setError("Informe seu nome");
            binding.nomeCompleto.requestFocus();
            return false;
        }

        // Validação customizada do CPF usando a sua ApiService
        if (cpf.isEmpty()) {
            binding.cpf.setError("Informe seu CPF");
            binding.cpf.requestFocus();
            return false;
        }
        if (!ApiService.validarCpf(cpf)) {
            binding.cpf.setError("CPF inválido");
            binding.cpf.requestFocus();
            return false;
        }

        if (cep.isEmpty() || cep.length() < 8) {
            binding.cep.setError("Informe um CEP válido");
            binding.cep.requestFocus();
            return false;
        }
        if (email.isEmpty()) {
            binding.emailCadastro.setError("Informe seu e-mail");
            binding.emailCadastro.requestFocus();
            return false;
        }
        if (senha.isEmpty()) {
            binding.senhaCadastro.setError("Informe uma senha");
            binding.senhaCadastro.requestFocus();
            return false;
        }
        if (senha.length() < 6) {
            binding.senhaCadastro.setError("A senha deve ter no mínimo 6 caracteres");
            binding.senhaCadastro.requestFocus();
            return false;
        }
        if (!senha.equals(confirmar)) {
            binding.confirmarSenha.setError("As senhas não coincidem");
            binding.confirmarSenha.requestFocus();
            return false;
        }
        return true;
    }

    private void cadastrarUsuario(View view, String nome, String cpf, String cep,
                                  String convenio, String autorizacao,
                                  String email, String senha) {
        binding.btnCriarConta.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, senha)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();
                        salvarDadosNoFirestore(uid, nome, cpf, cep, convenio, autorizacao, email);
                    } else {
                        binding.btnCriarConta.setEnabled(true);
                        String erro = task.getException() != null
                                ? task.getException().getMessage()
                                : "Erro ao criar conta";
                        Toast.makeText(getContext(), erro, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void salvarDadosNoFirestore(String uid, String nome, String cpf, String cep,
                                        String convenio, String autorizacao, String email) {
        Map<String, Object> paciente = new HashMap<>();
        paciente.put("nome", nome);
        paciente.put("cpf", cpf);
        paciente.put("cep", cep);
        paciente.put("logradouro", binding.logradouro.getText().toString().trim());
        paciente.put("bairro", binding.bairro.getText().toString().trim());
        paciente.put("cidade", binding.cidade.getText().toString().trim());
        paciente.put("uf", binding.uf.getText().toString().trim());
        paciente.put("convenio", convenio);
        paciente.put("autorizacaoConvenio", autorizacao);
        paciente.put("email", email);
        paciente.put("uid", uid);
        paciente.put("criadoEm", System.currentTimeMillis());

        db.collection("pacientes")
                .document(uid)
                .set(paciente)
                .addOnSuccessListener(unused -> {
                    // Evita login automático indesejado antes de mudar de tela
                    mAuth.signOut();

                    if (isAdded() && getActivity() != null) {
                        Toast.makeText(requireContext().getApplicationContext(),
                                "Conta criada com sucesso!", Toast.LENGTH_SHORT).show();

                        // Retorna de forma limpa para a tela de login sem dar crash
                        Navigation.findNavController(requireView()).popBackStack();
                    }
                })
                .addOnFailureListener(e -> {
                    binding.btnCriarConta.setEnabled(true);
                    Log.e("FIRESTORE", "Erro ao salvar dados", e);
                    Toast.makeText(getContext(),
                            "Erro ao salvar dados: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}