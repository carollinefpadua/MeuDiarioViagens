package br.edu.uemg.meudiarioviagens;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import br.edu.uemg.meudiarioviagens.DAO.ViagensDAO;
import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Tela 2: cadastro e edição de uma viagem
//Recursos: Câmera, GPS, Internet (Geocoder), Microfone e Notificação
public class Viagem extends AppCompatActivity implements LocationListener {

    //códigos das permissões e da câmera
    private static final int PERMISSAO_CAMERA = 10;
    private static final int PERMISSAO_LOCALIZACAO = 11;
    private static final int PERMISSAO_AUDIO = 12;
    private static final int REQUISICAO_FOTO = 1;

    private static final String CANAL_ID = "canal_viagens";

    TextView txtTituloTela, txtData, txtCoordenadas, txtStatusAudio;
    EditText edtTitulo, edtLocal, edtObservacoes;
    ImageView imgFoto;
    Button btnTirarFoto, btnLocalizacao, btnGravarAudio, btnOuvirAudio, btnSalvar;

    ViagemModel viagem;        //viagem que está sendo cadastrada/editada
    boolean edicao = false;    //true quando veio da lista para editar

    File arquivoFoto;          //arquivo da foto que a câmera vai criar
    String caminhoAudio;

    LocationManager locationManager;
    MediaRecorder gravador;
    MediaPlayer player;
    boolean gravando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viagem);

        //ligação XML <-> Java
        txtTituloTela = findViewById(R.id.txtTituloTela);
        txtData = findViewById(R.id.txtData);
        txtCoordenadas = findViewById(R.id.txtCoordenadas);
        txtStatusAudio = findViewById(R.id.txtStatusAudio);
        edtTitulo = findViewById(R.id.edtTitulo);
        edtLocal = findViewById(R.id.edtLocal);
        edtObservacoes = findViewById(R.id.edtObservacoes);
        imgFoto = findViewById(R.id.imgFoto);
        btnTirarFoto = findViewById(R.id.btnTirarFoto);
        btnLocalizacao = findViewById(R.id.btnLocalizacao);
        btnGravarAudio = findViewById(R.id.btnGravarAudio);
        btnOuvirAudio = findViewById(R.id.btnOuvirAudio);
        btnSalvar = findViewById(R.id.btnSalvar);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        criarCanalNotificacao();

        //se veio uma viagem pela Intent, é edição
        viagem = (ViagemModel) getIntent().getSerializableExtra("viagem");
        if(viagem != null){
            edicao = true;
            txtTituloTela.setText("Editar viagem");
            edtTitulo.setText(viagem.getTitulo());
            edtLocal.setText(viagem.getLocal());
            edtObservacoes.setText(viagem.getObservacoes());
            txtData.setText(viagem.getData());
            caminhoAudio = viagem.getCaminhoAudio();
            if(viagem.getCaminhoFoto() != null)
                arquivoFoto = new File(viagem.getCaminhoFoto());
        }else{
            viagem = new ViagemModel();
            txtData.setText(new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .format(new Date()));
        }

        //recupera o que já tinha sido feito se a tela foi recriada (ex.: girou a tela)
        if(savedInstanceState != null){
            String foto = savedInstanceState.getString("caminhoFoto");
            if(foto != null) arquivoFoto = new File(foto);
            caminhoAudio = savedInstanceState.getString("caminhoAudio");
            txtData.setText(savedInstanceState.getString("data"));
            if(savedInstanceState.containsKey("latitude")){
                viagem.setLatitude(savedInstanceState.getDouble("latitude"));
                viagem.setLongitude(savedInstanceState.getDouble("longitude"));
            }
        }

        mostrarFoto();
        mostrarCoordenadas();
        mostrarStatusAudio();

        btnTirarFoto.setOnClickListener(v -> {
            if(temPermissao(Manifest.permission.CAMERA)){
                tirarFoto();
            }else{
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.CAMERA}, PERMISSAO_CAMERA);
            }
        });

        txtData.setOnClickListener(v -> escolherData());

        btnLocalizacao.setOnClickListener(v -> {
            if(temPermissao(Manifest.permission.ACCESS_FINE_LOCATION)){
                buscarLocalizacao();
            }else{
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION},
                        PERMISSAO_LOCALIZACAO);
            }
        });

        btnGravarAudio.setOnClickListener(v -> {
            if(gravando){
                pararGravacao();
            }else if(temPermissao(Manifest.permission.RECORD_AUDIO)){
                iniciarGravacao();
            }else{
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSAO_AUDIO);
            }
        });

        btnOuvirAudio.setOnClickListener(v -> ouvirAudio());

        btnSalvar.setOnClickListener(v -> salvar());
    }

    private boolean temPermissao(String permissao){
        return ActivityCompat.checkSelfPermission(this, permissao)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean concedida = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if(!concedida){
            Toast.makeText(this, "Permissão negada", Toast.LENGTH_SHORT).show();
            return;
        }
        if(requestCode == PERMISSAO_CAMERA) tirarFoto();
        else if(requestCode == PERMISSAO_LOCALIZACAO) buscarLocalizacao();
        else if(requestCode == PERMISSAO_AUDIO) iniciarGravacao();
    }

    //==================== CÂMERA ====================

    private File obterPastaMidias(){
        File pasta = new File(getExternalFilesDir(null), "midias");
        //se a pasta não existir, cria a pasta
        if(!pasta.exists())
            pasta.mkdirs();
        return pasta;
    }

    private String dataHoraArquivo(){
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
    }

    public void tirarFoto(){
        arquivoFoto = new File(obterPastaMidias(), "FOTO_" + dataHoraArquivo() + ".jpg");
        Uri uriFoto = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                arquivoFoto
        );
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        //passa o caminho do arquivo para a câmera
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uriFoto);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION |
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try{
            startActivityForResult(intent, REQUISICAO_FOTO);
        }catch (Exception e){
            Toast.makeText(this, "Nenhum app de câmera encontrado", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarFoto(){
        if(arquivoFoto == null) return;
        Bitmap imagem = Imagens.carregarReduzida(arquivoFoto.getAbsolutePath(), 1024);
        if(imagem != null)
            imgFoto.setImageBitmap(imagem);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(requestCode == REQUISICAO_FOTO){
            if(resultCode == RESULT_OK && arquivoFoto != null && arquivoFoto.exists()){
                mostrarFoto();
                Toast.makeText(this, "Foto salva", Toast.LENGTH_SHORT).show();
            }else{
                //usuário cancelou: volta para a foto que já existia (se tiver)
                arquivoFoto = viagem.getCaminhoFoto() != null
                        ? new File(viagem.getCaminhoFoto()) : null;
            }
        }
    }

    //==================== DATA ====================

    private void escolherData(){
        Calendar c = Calendar.getInstance();
        try{
            Date atual = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .parse(txtData.getText().toString());
            if(atual != null) c.setTime(atual);
        }catch (Exception ignored){ }

        new DatePickerDialog(this, (view, ano, mes, dia) -> {
            //mes começa em 0 (janeiro = 0)
            txtData.setText(String.format(Locale.getDefault(),
                    "%02d/%02d/%04d", dia, mes + 1, ano));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    //==================== GPS ====================

    @SuppressLint("MissingPermission")
    private void buscarLocalizacao(){
        boolean gpsLigado = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean redeLigada = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if(!gpsLigado && !redeLigada){
            Toast.makeText(this, "Ative a localização do celular", Toast.LENGTH_LONG).show();
            return;
        }

        txtCoordenadas.setText("Buscando localização...");

        //1º tenta a última posição conhecida (resposta imediata)
        Location ultima = null;
        if(gpsLigado)
            ultima = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if(ultima == null && redeLigada)
            ultima = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if(ultima != null)
            atualizarLocalizacao(ultima);

        //2º pede uma posição nova (chega no onLocationChanged)
        String provedor = gpsLigado ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        locationManager.requestLocationUpdates(provedor, 0, 0, this);
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        atualizarLocalizacao(location);
        //já temos a posição: para de usar o GPS para economizar bateria
        locationManager.removeUpdates(this);
    }

    //Esses três métodos precisam existir para funcionar em Android antigos
    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) { }

    @Override
    public void onProviderEnabled(@NonNull String provider) { }

    @Override
    public void onProviderDisabled(@NonNull String provider) { }

    private void atualizarLocalizacao(Location location){
        viagem.setLatitude(location.getLatitude());
        viagem.setLongitude(location.getLongitude());
        mostrarCoordenadas();
        buscarEndereco(location.getLatitude(), location.getLongitude());
    }

    private void mostrarCoordenadas(){
        if(viagem.temLocalizacao()){
            txtCoordenadas.setText(String.format(Locale.US, "Lat: %.5f  Long: %.5f",
                    viagem.getLatitude(), viagem.getLongitude()));
        }
    }

    //INTERNET: transforma latitude/longitude em nome da cidade (Geocoder)
    //Roda em outra Thread porque acessar a rede na Thread principal trava a tela
    private void buscarEndereco(double latitude, double longitude){
        if(!Geocoder.isPresent()) return;
        new Thread(() -> {
            try{
                Geocoder geocoder = new Geocoder(Viagem.this, new Locale("pt", "BR"));
                List<Address> enderecos = geocoder.getFromLocation(latitude, longitude, 1);
                if(enderecos != null && !enderecos.isEmpty()){
                    Address end = enderecos.get(0);
                    String cidade = end.getLocality() != null
                            ? end.getLocality() : end.getSubAdminArea();
                    String estado = end.getAdminArea();
                    String texto = cidade != null ? cidade : "";
                    if(estado != null) texto += (texto.isEmpty() ? "" : " - ") + estado;
                    final String localEncontrado = texto;
                    //volta para a Thread principal para mexer na tela
                    runOnUiThread(() -> {
                        if(edtLocal.getText().toString().trim().isEmpty()
                                && !localEncontrado.isEmpty()){
                            edtLocal.setText(localEncontrado);
                        }
                    });
                }
            }catch (Exception e){
                //sem internet: o usuário digita a cidade manualmente
            }
        }).start();
    }

    //==================== MICROFONE ====================

    private void iniciarGravacao(){
        //para o áudio se estiver tocando
        pararPlayer();

        String novoAudio = new File(obterPastaMidias(),
                "AUDIO_" + dataHoraArquivo() + ".m4a").getAbsolutePath();
        try{
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                gravador = new MediaRecorder(this);
            }else{
                gravador = new MediaRecorder();
            }
            gravador.setAudioSource(MediaRecorder.AudioSource.MIC);
            gravador.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            gravador.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            gravador.setOutputFile(novoAudio);
            gravador.prepare();
            gravador.start();
            gravando = true;
            caminhoAudio = novoAudio;
            btnGravarAudio.setText("Parar gravação");
            txtStatusAudio.setText("Gravando...");
        }catch (Exception e){
            Toast.makeText(this, "Não foi possível gravar: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            liberarGravador();
        }
    }

    private void pararGravacao(){
        try{
            gravador.stop();
        }catch (Exception e){
            //acontece se parar logo depois de começar (gravação vazia)
            caminhoAudio = viagem.getCaminhoAudio();
        }
        liberarGravador();
        btnGravarAudio.setText("Gravar áudio");
        mostrarStatusAudio();
    }

    private void liberarGravador(){
        if(gravador != null){
            gravador.release();
            gravador = null;
        }
        gravando = false;
    }

    private void mostrarStatusAudio(){
        if(caminhoAudio != null && new File(caminhoAudio).exists()){
            txtStatusAudio.setText("Áudio gravado. Toque em Ouvir áudio.");
        }else{
            txtStatusAudio.setText("Nenhum áudio gravado");
        }
    }

    private void ouvirAudio(){
        if(gravando){
            Toast.makeText(this, "Pare a gravação primeiro", Toast.LENGTH_SHORT).show();
            return;
        }
        if(caminhoAudio == null || !new File(caminhoAudio).exists()){
            Toast.makeText(this, "Nenhum áudio gravado", Toast.LENGTH_SHORT).show();
            return;
        }
        pararPlayer();
        try{
            player = new MediaPlayer();
            player.setDataSource(caminhoAudio);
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

    //==================== SALVAR ====================

    private void salvar(){
        String titulo = edtTitulo.getText().toString().trim();
        String local = edtLocal.getText().toString().trim();
        if(titulo.isEmpty()){
            edtTitulo.setError("Digite um título");
            edtTitulo.requestFocus();
            return;
        }
        if(local.isEmpty()){
            edtLocal.setError("Digite o local ou use Pegar minha localização");
            edtLocal.requestFocus();
            return;
        }
        if(gravando) pararGravacao();

        viagem.setTitulo(titulo);
        viagem.setLocal(local);
        viagem.setData(txtData.getText().toString());
        viagem.setObservacoes(edtObservacoes.getText().toString().trim());
        viagem.setCaminhoFoto(arquivoFoto != null && arquivoFoto.exists()
                ? arquivoFoto.getAbsolutePath() : null);
        viagem.setCaminhoAudio(caminhoAudio != null && new File(caminhoAudio).exists()
                ? caminhoAudio : null);

        ViagensDAO viagensDAO = new ViagensDAO(Viagem.this);
        boolean ok = edicao ? viagensDAO.alterarViagem(viagem) : viagensDAO.salvarViagem(viagem);
        String erro = viagensDAO.msmErro;
        viagensDAO.close();

        if(ok){
            Toast.makeText(this, edicao ? "Viagem atualizada" : "Viagem salva",
                    Toast.LENGTH_SHORT).show();
            if(!edicao) enviarNotificacao(viagem);
            finish(); //volta para a lista
        }else{
            Toast.makeText(this, "Erro ao salvar: " + erro, Toast.LENGTH_LONG).show();
        }
    }

    //==================== NOTIFICAÇÃO ====================

    private void criarCanalNotificacao(){
        //Android 8.0+ exige um canal de notificação
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            NotificationChannel canal = new NotificationChannel(CANAL_ID,
                    "Viagens registradas", NotificationManager.IMPORTANCE_DEFAULT);
            canal.setDescription("Avisos do Meu Diário de Viagens");
            NotificationManager gerenciador =
                    (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            gerenciador.createNotificationChannel(canal);
        }
    }

    private void enviarNotificacao(ViagemModel v){
        //Android 13+: só envia se o usuário deu a permissão (pedida na tela inicial)
        if(Build.VERSION.SDK_INT >= 33 &&
                !temPermissao(Manifest.permission.POST_NOTIFICATIONS)){
            return;
        }
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Nova viagem no diário")
                .setContentText(v.getTitulo() + " - " + v.getLocal())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        try{
            NotificationManagerCompat.from(this).notify(v.getId().intValue(), builder.build());
        }catch (SecurityException ignored){ }
    }

    //==================== CICLO DE VIDA ====================

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if(arquivoFoto != null) outState.putString("caminhoFoto", arquivoFoto.getAbsolutePath());
        outState.putString("caminhoAudio", caminhoAudio);
        outState.putString("data", txtData.getText().toString());
        if(viagem.temLocalizacao()){
            outState.putDouble("latitude", viagem.getLatitude());
            outState.putDouble("longitude", viagem.getLongitude());
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if(gravando) pararGravacao();
        pararPlayer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        locationManager.removeUpdates(this);
        liberarGravador();
        pararPlayer();
    }
}
