package br.edu.uemg.meudiarioviagens;

import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.Locale;

import br.edu.uemg.meudiarioviagens.DAO.ViagensDAO;
import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Tela 3: detalhe de uma viagem (foto grande, dados, áudio e mini mapa)
public class DetalheViagem extends AppCompatActivity {

    TextView txtTitulo, txtDataLocal, txtCoordenadas, txtObservacoes;
    ImageView imgFoto;
    Button btnOuvirAudio, btnEditar, btnExcluir;
    MapView mapaDetalhe;
    MediaPlayer player;
    ViagemModel viagem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //Recomendação do OSMDROID (antes de carregar o layout com o mapa)
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_detalhe_viagem);

        txtTitulo = findViewById(R.id.txtTitulo);
        txtDataLocal = findViewById(R.id.txtDataLocal);
        txtCoordenadas = findViewById(R.id.txtCoordenadas);
        txtObservacoes = findViewById(R.id.txtObservacoes);
        imgFoto = findViewById(R.id.imgFoto);
        btnOuvirAudio = findViewById(R.id.btnOuvirAudio);
        btnEditar = findViewById(R.id.btnEditar);
        btnExcluir = findViewById(R.id.btnExcluir);
        mapaDetalhe = findViewById(R.id.mapaDetalhe);

        viagem = (ViagemModel) getIntent().getSerializableExtra("viagem");
        if(viagem == null){
            finish();
            return;
        }

        txtTitulo.setText(viagem.getTitulo());
        txtDataLocal.setText(viagem.getData() + " · " + viagem.getLocal());

        String obs = viagem.getObservacoes();
        txtObservacoes.setText(obs == null || obs.isEmpty() ? "Sem observações" : obs);

        Bitmap foto = Imagens.carregarReduzida(viagem.getCaminhoFoto(), 1024);
        if(foto != null) imgFoto.setImageBitmap(foto);

        //áudio: só mostra o botão se tiver gravação
        if(viagem.getCaminhoAudio() != null && new File(viagem.getCaminhoAudio()).exists()){
            btnOuvirAudio.setOnClickListener(v -> ouvirAudio());
        }else{
            btnOuvirAudio.setVisibility(View.GONE);
        }

        //mapa: só mostra se tiver localização
        if(viagem.temLocalizacao()){
            txtCoordenadas.setText(String.format(Locale.US, "Lat: %.5f  Long: %.5f",
                    viagem.getLatitude(), viagem.getLongitude()));
            configurarMapa();
        }else{
            txtCoordenadas.setText("Sem localização registrada");
            mapaDetalhe.setVisibility(View.GONE);
        }

        btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(DetalheViagem.this, Viagem.class);
            intent.putExtra("viagem", viagem);
            startActivity(intent);
            finish(); //ao salvar a edição, volta direto para a lista atualizada
        });

        btnExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void configurarMapa(){
        GeoPoint ponto = new GeoPoint(viagem.getLatitude(), viagem.getLongitude());
        mapaDetalhe.setTileSource(TileSourceFactory.MAPNIK);
        mapaDetalhe.setMultiTouchControls(false);
        mapaDetalhe.getController().setZoom(15.0);
        mapaDetalhe.getController().setCenter(ponto);

        Marker marcador = new Marker(mapaDetalhe);
        marcador.setPosition(ponto);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setTitle(viagem.getTitulo());
        mapaDetalhe.getOverlays().add(marcador);
    }

    private void confirmarExclusao(){
        new AlertDialog.Builder(this)
                .setTitle("Excluir viagem")
                .setMessage("Deseja excluir \"" + viagem.getTitulo() + "\"?")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    ViagensDAO viagensDAO = new ViagensDAO(DetalheViagem.this);
                    viagensDAO.deletarViagem(viagem);
                    viagensDAO.close();
                    Toast.makeText(this, "Viagem excluída", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void ouvirAudio(){
        pararPlayer();
        try{
            player = new MediaPlayer();
            player.setDataSource(viagem.getCaminhoAudio());
            player.prepare();
            player.start();
            player.setOnCompletionListener(mp -> pararPlayer());
        }catch (Exception e){
            Toast.makeText(this, "Não foi possível tocar o áudio", Toast.LENGTH_SHORT).show();
            pararPlayer();
        }
    }

    private void pararPlayer(){
        if(player != null){
            player.release();
            player = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(mapaDetalhe != null) mapaDetalhe.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if(mapaDetalhe != null) mapaDetalhe.onPause();
        pararPlayer();
    }
}
