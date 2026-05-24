package com.example.clinica4;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.clinica4.databinding.FragmentAgendamentoBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AgendamentoFragment extends Fragment {

    private FragmentAgendamentoBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth      mAuth;


    private String  dataSelecionada    = null;
    private String  horarioSelecionado = null;
    private String  medicoSelecionado  = null;
    private String  especialidadeSelecionada = null;
    private Button  ultimoBotaoHorario = null;
    private boolean isOrdemChegada     = false;


    private final List<String>              listaEspecialidades = new ArrayList<>();
    private final Map<String, List<String>> medicosPorEsp       = new HashMap<>();
    private final List<String>              horariosDisponiveis = new ArrayList<>();
    private final List<Consulta>            historicoConsultas  = new ArrayList<>();

    private static final int COLUNAS = 4;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAgendamentoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setupTipoConsulta();
        setupCalendario();
        setupBotoes();
        setupHistorico();
        carregarEspecialidades();
        carregarHistorico();
    }


    private void setupTipoConsulta() {
        binding.btnTipoAgendado.setOnClickListener(v -> setTipoAgendado());
        binding.btnTipoOrdemChegada.setOnClickListener(v -> setTipoOrdemChegada());

        setTipoAgendado();
    }

    private void setTipoAgendado() {
        isOrdemChegada = false;


        binding.btnTipoAgendado.setBackgroundResource(R.drawable.bg_btn_confirmar);
        binding.btnTipoAgendado.setTextColor(Color.WHITE);
        binding.btnTipoOrdemChegada.setBackgroundResource(R.drawable.bg_horario_disponivel);
        binding.btnTipoOrdemChegada.setTextColor(Color.parseColor("#4A90D9"));


        binding.cardCalendario.setVisibility(View.VISIBLE);
        binding.cardHorarios.setVisibility(View.VISIBLE);
        binding.cardAvisoOrdemChegada.setVisibility(View.GONE);
    }

    private void setTipoOrdemChegada() {
        isOrdemChegada = true;


        binding.btnTipoOrdemChegada.setBackgroundResource(R.drawable.bg_btn_confirmar);
        binding.btnTipoOrdemChegada.setTextColor(Color.WHITE);
        binding.btnTipoAgendado.setBackgroundResource(R.drawable.bg_horario_disponivel);
        binding.btnTipoAgendado.setTextColor(Color.parseColor("#4A90D9"));


        binding.cardCalendario.setVisibility(View.GONE);
        binding.cardHorarios.setVisibility(View.GONE);
        binding.cardAvisoOrdemChegada.setVisibility(View.VISIBLE);


        dataSelecionada    = null;
        horarioSelecionado = null;
    }


    private void carregarEspecialidades() {
        binding.progressMedicos.setVisibility(View.VISIBLE);

        db.collection("especialidades").get()
                .addOnSuccessListener(snapshots -> {
                    listaEspecialidades.clear();
                    medicosPorEsp.clear();
                    listaEspecialidades.add("Selecione a especialidade");

                    for (QueryDocumentSnapshot doc : snapshots) {
                        String nome = doc.getString("nome");
                        if (nome != null) {
                            listaEspecialidades.add(nome);
                        }
                    }

                    // Se Firestore vazio, usa mock
                    if (listaEspecialidades.size() == 1) {
                        usarEspecialidadesMock();
                    }

                    setupSpinnerEspecialidade();
                    binding.progressMedicos.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    usarEspecialidadesMock();
                    setupSpinnerEspecialidade();
                    binding.progressMedicos.setVisibility(View.GONE);
                });
    }

    private void usarEspecialidadesMock() {
        listaEspecialidades.clear();
        listaEspecialidades.add("Selecione a especialidade");
        listaEspecialidades.add("Clínico Geral");
        listaEspecialidades.add("Cardiologia");
        listaEspecialidades.add("Dermatologia");
        listaEspecialidades.add("Ortopedia");
        listaEspecialidades.add("Pediatria");
        listaEspecialidades.add("Neurologia");


        medicosPorEsp.put("Clínico Geral",  listOf("Selecione", "Dr. Carlos Silva",    "Dra. Ana Souza"));
        medicosPorEsp.put("Cardiologia",    listOf("Selecione", "Dr. Roberto Lima",    "Dra. Fernanda Costa"));
        medicosPorEsp.put("Dermatologia",   listOf("Selecione", "Dra. Juliana Neves",  "Dr. Paulo Mendes"));
        medicosPorEsp.put("Ortopedia",      listOf("Selecione", "Dr. Marcos Oliveira", "Dra. Renata Alves"));
        medicosPorEsp.put("Pediatria",      listOf("Selecione", "Dra. Camila Torres",  "Dr. Eduardo Ramos"));
        medicosPorEsp.put("Neurologia",     listOf("Selecione", "Dr. André Martins",   "Dra. Patrícia Gomes"));
    }

    private List<String> listOf(String... items) {
        List<String> list = new ArrayList<>();
        for (String item : items) list.add(item);
        return list;
    }


    private void setupSpinnerEspecialidade() {
        ArrayAdapter<String> adp = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                listaEspecialidades);
        adp.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerEspecialidade.setAdapter(adp);

        atualizarSpinnerMedico(listOf("Selecione a especialidade primeiro"));

        binding.spinnerEspecialidade.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        especialidadeSelecionada = listaEspecialidades.get(pos);
                        if (medicosPorEsp.containsKey(especialidadeSelecionada)) {
                            atualizarSpinnerMedico(medicosPorEsp.get(especialidadeSelecionada));
                        } else {
                            // Busca médicos do Firestore para essa especialidade
                            carregarMedicosDoFirestore(especialidadeSelecionada);
                        }
                        medicoSelecionado = null;
                        limparHorarios();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> p) {}
                });

        binding.spinnerMedico.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        String medico = (String) p.getItemAtPosition(pos);
                        if (!"Selecione".equals(medico)
                                && !"Selecione a especialidade primeiro".equals(medico)) {
                            medicoSelecionado = medico;
                            if (dataSelecionada != null && !isOrdemChegada) {
                                carregarHorarios();
                            }
                        } else {
                            medicoSelecionado = null;
                            limparHorarios();
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> p) {}
                });
    }

    private void atualizarSpinnerMedico(List<String> medicos) {
        ArrayAdapter<String> adp = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                medicos);
        adp.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerMedico.setAdapter(adp);
    }

    // ── Carregar Médicos do Firestore ─────────────────────────────────────
    private void carregarMedicosDoFirestore(String especialidade) {
        binding.progressMedicos.setVisibility(View.VISIBLE);

        db.collection("medicos")
                .whereEqualTo("especialidade", especialidade)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<String> medicos = new ArrayList<>();
                    medicos.add("Selecione");
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String nome = doc.getString("nome");
                        if (nome != null) medicos.add(nome);
                    }
                    if (medicos.size() == 1) medicos.add("Nenhum médico cadastrado");
                    medicosPorEsp.put(especialidade, medicos);
                    atualizarSpinnerMedico(medicos);
                    binding.progressMedicos.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    atualizarSpinnerMedico(listOf("Selecione", "Erro ao carregar médicos"));
                    binding.progressMedicos.setVisibility(View.GONE);
                });
    }

    // ── Calendário ────────────────────────────────────────────────────────
    private void setupCalendario() {
        binding.calendarView.setMinDate(System.currentTimeMillis() - 1000);

        binding.calendarView.setOnDateChangeListener((view, year, month, day) -> {
            dataSelecionada = String.format(Locale.getDefault(),
                    "%02d/%02d/%04d", day, month + 1, year);
            binding.tvDataSelecionada.setText("Data: " + dataSelecionada);

            horarioSelecionado = null;
            ultimoBotaoHorario = null;
            binding.tvHorarioSelecionado.setText("Nenhum horário selecionado");

            if (medicoSelecionado != null) {
                carregarHorarios();
            } else {
                limparHorarios();
                Toast.makeText(requireContext(),
                        "Selecione um médico para ver os horários.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void carregarHorarios() {
        binding.progressHorarios.setVisibility(View.VISIBLE);
        binding.tableHorarios.removeAllViews();


        db.collection("horarios")
                .whereEqualTo("medico", medicoSelecionado)
                .whereEqualTo("data", dataSelecionada)
                .whereEqualTo("disponivel", true)
                .get()
                .addOnSuccessListener(snapshots -> {
                    horariosDisponiveis.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String h = doc.getString("horario");
                        if (h != null) horariosDisponiveis.add(h);
                    }


                    if (horariosDisponiveis.isEmpty()) {
                        horariosDisponiveis.add("08:00"); horariosDisponiveis.add("08:30");
                        horariosDisponiveis.add("09:00"); horariosDisponiveis.add("09:30");
                        horariosDisponiveis.add("10:00"); horariosDisponiveis.add("10:30");
                        horariosDisponiveis.add("14:00"); horariosDisponiveis.add("14:30");
                        horariosDisponiveis.add("15:00"); horariosDisponiveis.add("15:30");
                        horariosDisponiveis.add("16:00"); horariosDisponiveis.add("16:30");
                    }

                    renderizarHorarios();
                    binding.progressHorarios.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {

                    horariosDisponiveis.clear();
                    horariosDisponiveis.add("08:00"); horariosDisponiveis.add("08:30");
                    horariosDisponiveis.add("09:00"); horariosDisponiveis.add("09:30");
                    horariosDisponiveis.add("10:00"); horariosDisponiveis.add("10:30");
                    horariosDisponiveis.add("14:00"); horariosDisponiveis.add("14:30");
                    horariosDisponiveis.add("15:00"); horariosDisponiveis.add("15:30");
                    horariosDisponiveis.add("16:00"); horariosDisponiveis.add("16:30");
                    renderizarHorarios();
                    binding.progressHorarios.setVisibility(View.GONE);
                });
    }

    private void renderizarHorarios() {
        binding.tableHorarios.removeAllViews();
        ultimoBotaoHorario = null;

        TableRow row = null;
        for (int i = 0; i < horariosDisponiveis.size(); i++) {
            if (i % COLUNAS == 0) {
                row = new TableRow(requireContext());
                row.setLayoutParams(new TableLayout.LayoutParams(
                        TableLayout.LayoutParams.MATCH_PARENT,
                        TableLayout.LayoutParams.WRAP_CONTENT));
                binding.tableHorarios.addView(row);
            }

            final String horario = horariosDisponiveis.get(i);
            Button btn = new Button(requireContext());
            btn.setText(horario);
            btn.setTextSize(13f);
            btn.setAllCaps(false);
            btn.setTypeface(null, Typeface.NORMAL);
            btn.setBackgroundResource(R.drawable.bg_horario_disponivel);
            btn.setTextColor(Color.parseColor("#4A90D9"));

            TableRow.LayoutParams lp = new TableRow.LayoutParams(
                    0, TableRow.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(4, 4, 4, 4);
            btn.setLayoutParams(lp);

            btn.setOnClickListener(v -> selecionarHorario(btn, horario));
            if (row != null) row.addView(btn);
        }
    }

    private void limparHorarios() {
        binding.tableHorarios.removeAllViews();
        horarioSelecionado = null;
        ultimoBotaoHorario = null;
        binding.tvHorarioSelecionado.setText("Nenhum horário selecionado");
    }

    private void selecionarHorario(Button btn, String horario) {
        if (ultimoBotaoHorario != null) {
            ultimoBotaoHorario.setBackgroundResource(R.drawable.bg_horario_disponivel);
            ultimoBotaoHorario.setTextColor(Color.parseColor("#4A90D9"));
        }
        btn.setBackgroundResource(R.drawable.bg_horario_selecionado);
        btn.setTextColor(Color.WHITE);
        horarioSelecionado = horario;
        ultimoBotaoHorario = btn;
        binding.tvHorarioSelecionado.setText("Horário: " + horario);
    }


    private void setupBotoes() {
        binding.btnConfirmarAgendamento.setOnClickListener(v -> confirmarAgendamento());
        binding.btnCancelarAgendamento.setOnClickListener(v -> cancelarAgendamento());
    }

    private void confirmarAgendamento() {
        if (medicoSelecionado == null) {
            Toast.makeText(requireContext(), "Selecione um médico.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isOrdemChegada) {
            if (dataSelecionada == null) {
                Toast.makeText(requireContext(), "Selecione uma data.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (horarioSelecionado == null) {
                Toast.makeText(requireContext(), "Selecione um horário.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        String tipo    = isOrdemChegada ? "Ordem de Chegada" : "Agendado";
        String dataExib = isOrdemChegada ? "Ordem de chegada" : dataSelecionada;
        String horaExib = isOrdemChegada ? "-" : horarioSelecionado;

        String msg = "Médico: "        + medicoSelecionado       + "\n"
                   + "Especialidade: " + especialidadeSelecionada + "\n"
                   + "Tipo: "          + tipo                     + "\n"
                   + "Data: "          + dataExib                 + "\n"
                   + "Horário: "       + horaExib;

        new AlertDialog.Builder(requireContext())
                .setTitle("Confirmar Agendamento")
                .setMessage(msg)
                .setPositiveButton("Confirmar", (dialog, which) ->
                        salvarAgendamentoNoFirestore())
                .setNegativeButton("Voltar", null)
                .show();
    }


    private void salvarAgendamentoNoFirestore() {
        if (mAuth.getCurrentUser() == null) return;

        binding.btnConfirmarAgendamento.setEnabled(false);
        String uid = mAuth.getCurrentUser().getUid();

        Map<String, Object> consulta = new HashMap<>();
        consulta.put("medico",        medicoSelecionado);
        consulta.put("especialidade", especialidadeSelecionada);
        consulta.put("tipo",          isOrdemChegada ? "Ordem de Chegada" : "Agendado");
        consulta.put("data",          isOrdemChegada ? "Ordem de chegada" : dataSelecionada);
        consulta.put("horario",       isOrdemChegada ? "-" : horarioSelecionado);
        consulta.put("observacoes",   binding.etObservacoes.getText().toString().trim());
        consulta.put("status",        "Confirmada");
        consulta.put("criadoEm",      System.currentTimeMillis());

        db.collection("pacientes")
                .document(uid)
                .collection("consultas")
                .add(consulta)
                .addOnSuccessListener(ref -> {
                    // Adiciona no histórico local
                    historicoConsultas.add(0, new Consulta(
                            medicoSelecionado,
                            especialidadeSelecionada,
                            isOrdemChegada ? "Ordem de chegada" : dataSelecionada,
                            isOrdemChegada ? "-" : horarioSelecionado,
                            "Confirmada"));
                    binding.recyclerHistorico.getAdapter().notifyItemInserted(0);
                    binding.recyclerHistorico.scrollToPosition(0);

                    Toast.makeText(requireContext(),
                            "Consulta agendada com sucesso!", Toast.LENGTH_LONG).show();
                    limparFormulario();
                    binding.btnConfirmarAgendamento.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(requireContext(),
                            "Erro ao salvar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    binding.btnConfirmarAgendamento.setEnabled(true);
                });
    }

    private void cancelarAgendamento() {
        boolean semDados = !isOrdemChegada
                && dataSelecionada == null
                && horarioSelecionado == null
                && medicoSelecionado == null;

        if (semDados) {
            Toast.makeText(requireContext(),
                    "Nenhum agendamento em andamento.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Cancelar")
                .setMessage("Deseja limpar o agendamento em andamento?")
                .setPositiveButton("Sim", (dialog, which) -> limparFormulario())
                .setNegativeButton("Não", null)
                .show();
    }

    private void limparFormulario() {
        binding.spinnerEspecialidade.setSelection(0);
        atualizarSpinnerMedico(listOf("Selecione a especialidade primeiro"));
        dataSelecionada         = null;
        horarioSelecionado      = null;
        medicoSelecionado       = null;
        especialidadeSelecionada = null;
        ultimoBotaoHorario      = null;
        binding.tvDataSelecionada.setText("Nenhuma data selecionada");
        binding.tvHorarioSelecionado.setText("Nenhum horário selecionado");
        binding.etObservacoes.setText("");
        binding.tableHorarios.removeAllViews();
        binding.calendarView.setDate(System.currentTimeMillis(), false, true);
        setTipoAgendado();
    }


    private void setupHistorico() {
        binding.recyclerHistorico.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerHistorico.setAdapter(new HistoricoAdapter(historicoConsultas));
    }

    private void carregarHistorico() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("pacientes")
                .document(uid)
                .collection("consultas")
                .orderBy("criadoEm", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    historicoConsultas.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        historicoConsultas.add(new Consulta(
                                doc.getString("medico"),
                                doc.getString("especialidade"),
                                doc.getString("data"),
                                doc.getString("horario"),
                                doc.getString("status")));
                    }
                    binding.recyclerHistorico.getAdapter().notifyDataSetChanged();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


    public static class Consulta {
        public final String medico, especialidade, data, horario, status;

        public Consulta(String medico, String especialidade,
                        String data, String horario, String status) {
            this.medico        = medico;
            this.especialidade = especialidade;
            this.data          = data;
            this.horario       = horario;
            this.status        = status;
        }
    }


    static class HistoricoAdapter extends RecyclerView.Adapter<HistoricoAdapter.VH> {

        private final List<Consulta> lista;

        HistoricoAdapter(List<Consulta> lista) { this.lista = lista; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_historico_consulta, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Consulta c = lista.get(position);
            holder.tvMedico.setText(c.medico);
            holder.tvEspecialidade.setText(c.especialidade);
            holder.tvDataHora.setText(c.data + " às " + c.horario);
            holder.tvStatus.setText(c.status);

            int cor;
            switch (c.status != null ? c.status : "") {
                case "Confirmada": cor = Color.parseColor("#2E7D32"); break;
                case "Cancelada":  cor = Color.parseColor("#C62828"); break;
                default:           cor = Color.parseColor("#F57C00"); break;
            }
            holder.viewStatusBar.setBackgroundColor(cor);
            holder.tvStatus.setTextColor(cor);
        }

        @Override
        public int getItemCount() { return lista.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final View     viewStatusBar;
            final TextView tvMedico, tvEspecialidade, tvDataHora, tvStatus;

            VH(@NonNull View itemView) {
                super(itemView);
                viewStatusBar   = itemView.findViewById(R.id.viewStatusBar);
                tvMedico        = itemView.findViewById(R.id.tvItemMedico);
                tvEspecialidade = itemView.findViewById(R.id.tvItemEspecialidade);
                tvDataHora      = itemView.findViewById(R.id.tvItemDataHora);
                tvStatus        = itemView.findViewById(R.id.tvItemStatus);
            }
        }
    }
}
