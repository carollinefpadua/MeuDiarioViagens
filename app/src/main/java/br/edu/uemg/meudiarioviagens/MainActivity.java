package br.edu.uemg.meudiarioviagens;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import br.edu.uemg.meudiarioviagens.DAO.ViagensDAO;
import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Tela 1: lista de viagens
public class MainActivity extends AppCompatActivity implements SensorEventListener {

    //Giroscópio: velocidade de giro (rad/s) que dispara uma nova viagem
    private static final float LIMITE_GIRO = 6.0f;
    //tempo mínimo entre dois disparos (ms), para não abrir várias telas
    private static final long INTERVALO_GIRO = 2000;

    ListView lstViagens;
    TextView txtVazio;
    TextView txtDica;
    Button btnNovaViagem;
    Button btnMapa;
    ViagensDAO viagensDAO;
    ArrayList<ViagemModel> listaViagens;
    ViagemModel viagemSelecionada;
    ViagensAdapter adapter;

    SensorManager sensorManager;
    Sensor giroscopio;
    long ultimoGiro = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        lstViagens = findViewById(R.id.listaViagens);
        txtVazio = findViewById(R.id.txtVazio);
        txtDica = findViewById(R.id.txtDica);
        btnNovaViagem = findViewById(R.id.btnNovaViagem);
        btnMapa = findViewById(R.id.btnMapa);

        btnNovaViagem.setOnClickListener(v -> abrirNovaViagem());

        btnMapa.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, Mapa.class);
            startActivity(intent);
        });

        //toque: abre o detalhe da viagem
        lstViagens.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view,
                                    int position, long id) {
                ViagemModel selecionada = (ViagemModel) adapterView.getItemAtPosition(position);
                Intent intent = new Intent(MainActivity.this, DetalheViagem.class);
                intent.putExtra("viagem", selecionada);
                startActivity(intent);
            }
        });

        //toque longo: guarda qual foi escolhida para o menu de contexto
        lstViagens.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> adapterView, View view,
                                           int position, long id) {
                viagemSelecionada = (ViagemModel) adapterView.getItemAtPosition(position);
                return false;
            }
        });
        registerForContextMenu(lstViagens);

        //Sensores: giroscópio
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        giroscopio = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        if(giroscopio == null){
            txtDica.setText("Este aparelho não tem giroscópio. Use o botão Nova viagem.");
        }

        //Android 13+: pede permissão para avisar quando uma viagem for salva
        if(Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    private void abrirNovaViagem(){
        Intent intent = new Intent(MainActivity.this, Viagem.class);
        startActivity(intent);
    }

    public void carregarListaViagens(){
        viagensDAO = new ViagensDAO(MainActivity.this);
        listaViagens = viagensDAO.listarViagens();
        viagensDAO.close();

        adapter = new ViagensAdapter(MainActivity.this, listaViagens);
        lstViagens.setAdapter(adapter);

        //mostra a mensagem de lista vazia quando não tem viagens
        boolean vazia = listaViagens.isEmpty();
        txtVazio.setVisibility(vazia ? View.VISIBLE : View.GONE);
        lstViagens.setVisibility(vazia ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarListaViagens();
        if(giroscopio != null){
            sensorManager.registerListener(this, giroscopio, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        //para de ouvir o sensor quando a tela não está visível (economiza bateria)
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        MenuItem menuDelete = menu.add("Excluir viagem");
        menuDelete.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                viagensDAO = new ViagensDAO(MainActivity.this);
                viagensDAO.deletarViagem(viagemSelecionada);
                viagensDAO.close();
                Toast.makeText(MainActivity.this, "Viagem excluída", Toast.LENGTH_SHORT).show();
                carregarListaViagens();
                return true;
            }
        });
    }

    //Giroscópio: values[0..2] = velocidade de giro nos eixos x, y e z (rad/s)
    @Override
    public void onSensorChanged(SensorEvent sensorEvent) {
        float x = sensorEvent.values[0];
        float y = sensorEvent.values[1];
        float z = sensorEvent.values[2];
        double velocidade = Math.sqrt(x * x + y * y + z * z);

        long agora = System.currentTimeMillis();
        if(velocidade > LIMITE_GIRO && agora - ultimoGiro > INTERVALO_GIRO){
            ultimoGiro = agora;
            Toast.makeText(this, "Giro detectado: nova viagem!", Toast.LENGTH_SHORT).show();
            abrirNovaViagem();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int i) {

    }
}
