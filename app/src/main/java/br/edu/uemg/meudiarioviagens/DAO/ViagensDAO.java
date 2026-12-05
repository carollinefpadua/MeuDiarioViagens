package br.edu.uemg.meudiarioviagens.DAO;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

import br.edu.uemg.meudiarioviagens.Model.ViagemModel;

//Acesso ao banco SQLite (CRUD das viagens)
public class ViagensDAO extends SQLiteOpenHelper {
    private static final String DATABASE = "diarioviagens";
    private static final int VERSION = 1;
    public String msmErro = "";

    public ViagensDAO(Context context){
        super(context, DATABASE, null, VERSION);
        msmErro = "";
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase) {
        String sql = "CREATE TABLE viagens(" +
                "id            INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "titulo        TEXT    NOT NULL, " +
                "local         TEXT    NOT NULL, " +
                "data          TEXT    NOT NULL, " +
                "observacoes   TEXT, " +
                "caminho_foto  TEXT, " +
                "caminho_audio TEXT, " +
                "latitude      REAL, " +
                "longitude     REAL);";
        sqLiteDatabase.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase sqLiteDatabase, int oldVersion, int newVersion) {
        if(oldVersion != newVersion){
            String sql = "DROP TABLE IF EXISTS viagens";
            sqLiteDatabase.execSQL(sql);
            onCreate(sqLiteDatabase);
        }
    }

    private ContentValues montarValores(ViagemModel viagem){
        ContentValues values = new ContentValues();
        values.put("titulo", viagem.getTitulo());
        values.put("local", viagem.getLocal());
        values.put("data", viagem.getData());
        values.put("observacoes", viagem.getObservacoes());
        values.put("caminho_foto", viagem.getCaminhoFoto());
        values.put("caminho_audio", viagem.getCaminhoAudio());
        values.put("latitude", viagem.getLatitude());
        values.put("longitude", viagem.getLongitude());
        return values;
    }

    public boolean salvarViagem(ViagemModel viagem){
        try{
            long id = getWritableDatabase().insert("viagens", null, montarValores(viagem));
            viagem.setId(id);
            return id != -1;
        }catch (Exception e){
            msmErro = e.getMessage();
            return false;
        }
    }

    public boolean alterarViagem(ViagemModel viagem){
        try{
            String[] args = {viagem.getId().toString()};
            getWritableDatabase().update("viagens", montarValores(viagem), "id=?", args);
            return true;
        }catch (Exception e){
            msmErro = e.getMessage();
            return false;
        }
    }

    public boolean deletarViagem(ViagemModel viagem){
        try{
            String[] args = {viagem.getId().toString()};
            getWritableDatabase().delete("viagens", "id=?", args);
            return true;
        }catch (Exception e){
            msmErro = e.getMessage();
            return false;
        }
    }

    //retorna a lista de viagens, das mais recentes para as mais antigas
    public ArrayList<ViagemModel> listarViagens(){
        String[] colunas = {"id", "titulo", "local", "data", "observacoes",
                "caminho_foto", "caminho_audio", "latitude", "longitude"};
        Cursor cursor = getReadableDatabase().query("viagens", colunas,
                null, null, null, null, "id DESC");
        ArrayList<ViagemModel> resposta = new ArrayList<>();
        while(cursor.moveToNext()){
            ViagemModel v = new ViagemModel();
            v.setId(cursor.getLong(0));
            v.setTitulo(cursor.getString(1));
            v.setLocal(cursor.getString(2));
            v.setData(cursor.getString(3));
            v.setObservacoes(cursor.getString(4));
            v.setCaminhoFoto(cursor.getString(5));
            v.setCaminhoAudio(cursor.getString(6));
            v.setLatitude(cursor.isNull(7) ? null : cursor.getDouble(7));
            v.setLongitude(cursor.isNull(8) ? null : cursor.getDouble(8));
            resposta.add(v);
        }
        cursor.close();
        return resposta;
    }
}
