package com.example.clinica4;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.clinica4.databinding.FragmentHomeBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private FirebaseFirestore   db;
    private FirebaseAuth        mAuth;

    // Lista completa de consultas (Firestore + mock)
    private final List<Consulta> todasConsultas = new ArrayList<>();

    // Adapter para o dia selecionado
    private ConsultaAdapter adapterDia;
    // Adapter para próximas consultas
    private ConsultaAdapter adapterProximas;

    // Data selecionada no calendário (formato dd/MM/yyyy)
    private String dataSelecionada;

    // ── Ciclo de vida ─────────────────────────────────────────────────────
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        setupSaudacao();
        setupAdapters();
        setupCalendario();
        carregarConsultas();
    }

    // ── Saudação com nome do usuário ──────────────────────────────────────
    private void setupSaudacao() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null && user.getDisplayName() != null && !user.getDisplayName().isEmpty()) {
            binding.tvSaudacao.setText("Olá, " + user.getDisplayName().split(" ")[0] + "!");
        } else if (user != null) {
            // Busca nome no Firestore
            db.collection("pacientes").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.getString("nome") != null) {
                            String primeiroNome = doc.getString("nome").split(" ")[0];
                            binding.tvSaudacao.setText("Olá, " + primeiroNome + "!");
                        }
                    });
        }
    }

    // ── Adapters ──────────────────────────────────────────────────────────
    private void setupAdapters() {
        adapterDia = new ConsultaAdapter(new ArrayList<>());
        binding.recyclerConsultasDia.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerConsultasDia.setAdapter(adapterDia);

        adapterProximas = new ConsultaAdapter(new ArrayList<>());
        binding.recyclerProximasConsultas.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerProximasConsultas.setAdapter(adapterProximas);
    }

    // ── Calendário ────────────────────────────────────────────────────────
    private void setupCalendario() {
        // Data de hoje como padrão
        dataSelecionada = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date());
        binding.tvTituloDia.setText("Consultas de hoje (" + dataSelecionada + ")");

        binding.calendarViewHome.setOnDateChangeListener((view, year, month, day) -> {
            dataSelecionada = String.format(Locale.getDefault(),
                    "%02d/%02d/%04d", day, month + 1, year);
            binding.tvTituloDia.setText("Consultas do dia " + dataSelecionada);
            filtrarConsultasDia();
        });
    }

    // ── Carregar consultas do Firestore ───────────────────────────────────
    private void carregarConsultas() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("pacientes")
                .document(user.getUid())
                .collection("consultas")
                .get()
                .addOnSuccessListener(snapshots -> {
                    todasConsultas.clear();

                    // Dados do Firestore
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String medico        = doc.getString("medico");
                        String especialidade = doc.getString("especialidade");
                        String data          = doc.getString("data");
                        String horario       = doc.getString("horario");
                        String status        = doc.getString("status");

                        if (medico != null && data != null) {
                            todasConsultas.add(new Consulta(
                                    medico, especialidade, data, horario, status));
                        }
                    }

                    // Se não veio nada do Firestore, adiciona mock
                    if (todasConsultas.isEmpty()) {
                        adicionarMock();
                    }

                    atualizarListas();
                })
                .addOnFailureListener(e -> {
                    // Falha na busca → usa mock
                    todasConsultas.clear();
                    adicionarMock();
                    atualizarListas();
                    Toast.makeText(requireContext(),
                            "Usando dados de exemplo.", Toast.LENGTH_SHORT).show();
                });
    }

    // ── Dados mock ────────────────────────────────────────────────────────
    private void adicionarMock() {
        // Pega a data de hoje para ter pelo menos uma consulta visível
        String hoje = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date());

        // Próxima semana
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        String proximaSemana = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(cal.getTime());

        todasConsultas.add(new Consulta(
                "Dr. Carlos Silva", "Clínico Geral", hoje, "09:00", "Confirmada"));
        todasConsultas.add(new Consulta(
                "Dra. Ana Souza", "Cardiologia", proximaSemana, "14:30", "Confirmada"));
        todasConsultas.add(new Consulta(
                "Dr. Roberto Lima", "Dermatologia", proximaSemana, "10:00", "Pendente"));
    }

    // ── Atualizar as duas listas ──────────────────────────────────────────
    private void atualizarListas() {
        filtrarConsultasDia();
        filtrarProximasConsultas();
    }

    // ── Filtrar consultas do dia selecionado ──────────────────────────────
    private void filtrarConsultasDia() {
        List<Consulta> doDia = new ArrayList<>();
        for (Consulta c : todasConsultas) {
            if (dataSelecionada.equals(c.data)) {
                doDia.add(c);
            }
        }

        adapterDia.atualizar(doDia);

        if (doDia.isEmpty()) {
            binding.tvSemConsultaDia.setVisibility(View.VISIBLE);
            binding.recyclerConsultasDia.setVisibility(View.GONE);
        } else {
            binding.tvSemConsultaDia.setVisibility(View.GONE);
            binding.recyclerConsultasDia.setVisibility(View.VISIBLE);
        }
    }

    // ── Filtrar próximas consultas (hoje em diante) ───────────────────────
    private void filtrarProximasConsultas() {
        String hoje = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date());

        List<Consulta> proximas = new ArrayList<>();
        for (Consulta c : todasConsultas) {
            if (compararDatas(c.data, hoje) >= 0) {
                proximas.add(c);
            }
        }

        adapterProximas.atualizar(proximas);

        if (proximas.isEmpty()) {
            binding.tvSemProximasConsultas.setVisibility(View.VISIBLE);
            binding.recyclerProximasConsultas.setVisibility(View.GONE);
        } else {
            binding.tvSemProximasConsultas.setVisibility(View.GONE);
            binding.recyclerProximasConsultas.setVisibility(View.VISIBLE);
        }
    }

    // ── Comparar datas no formato dd/MM/yyyy ──────────────────────────────
    private int compararDatas(String data1, String data2) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date d1 = sdf.parse(data1);
            Date d2 = sdf.parse(data2);
            if (d1 == null || d2 == null) return 0;
            return d1.compareTo(d2);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // ═════════════════════════════════════════════════════════════════════
    // Modelo de Consulta
    // ═════════════════════════════════════════════════════════════════════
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

    // ═════════════════════════════════════════════════════════════════════
    // Adapter
    // ═════════════════════════════════════════════════════════════════════
    static class ConsultaAdapter extends RecyclerView.Adapter<ConsultaAdapter.VH> {

        private final List<Consulta> lista;

        ConsultaAdapter(List<Consulta> lista) { this.lista = lista; }

        void atualizar(List<Consulta> novaLista) {
            lista.clear();
            lista.addAll(novaLista);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_consulta_home, parent, false);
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
                default:           cor = Color.parseColor("#F57C00"); break; // Pendente = laranja
            }
            holder.viewBarra.setBackgroundColor(cor);
            holder.tvStatus.setTextColor(cor);
        }

        @Override
        public int getItemCount() { return lista.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final View     viewBarra;
            final TextView tvMedico, tvEspecialidade, tvDataHora, tvStatus;

            VH(@NonNull View itemView) {
                super(itemView);
                viewBarra       = itemView.findViewById(R.id.viewBarraStatus);
                tvMedico        = itemView.findViewById(R.id.tvItemMedico);
                tvEspecialidade = itemView.findViewById(R.id.tvItemEspecialidade);
                tvDataHora      = itemView.findViewById(R.id.tvItemDataHora);
                tvStatus        = itemView.findViewById(R.id.tvItemStatus);
            }
        }
    }
}
