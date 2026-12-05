package br.edu.uemg.meudiarioviagens;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;

//Funções de apoio para carregar fotos sem estourar a memória
public class Imagens {

    //Carrega a foto reduzida para mais ou menos "tamanhoMaximo" pixels de lado.
    //Retorna null se o arquivo não existir.
    public static Bitmap carregarReduzida(String caminho, int tamanhoMaximo){
        if(caminho == null || !new File(caminho).exists())
            return null;

        //1º passo: só lê o tamanho da imagem, sem carregar
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(caminho, opcoes);

        //2º passo: calcula quanto reduzir (sempre potência de 2)
        int reducao = 1;
        while(opcoes.outWidth / (reducao * 2) >= tamanhoMaximo &&
              opcoes.outHeight / (reducao * 2) >= tamanhoMaximo){
            reducao *= 2;
        }

        //3º passo: carrega a imagem já reduzida
        opcoes.inJustDecodeBounds = false;
        opcoes.inSampleSize = reducao;
        return BitmapFactory.decodeFile(caminho, opcoes);
    }
}
